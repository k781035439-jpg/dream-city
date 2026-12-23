<?php
/* الطلبات: إنشاء طلب، متابعة الحالة، رسائل الزبون */
date_default_timezone_set('Asia/Aden');
header('Content-Type: application/json; charset=UTF-8');
$file = __DIR__ . '/orders.json';
function load_orders($f) { return is_file($f) ? (json_decode(file_get_contents($f), true) ?: []) : []; }
function save_orders($f, $o) { return file_put_contents($f, json_encode($o, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX) !== false; }

// متابعة الطلب من الزبون
if (isset($_GET['status'])) {
    $id = (string)$_GET['status'];
    foreach (load_orders($file) as $o) {
        if ($o['id'] === $id) {
            echo json_encode(['ok' => true, 'status' => $o['status'], 'driver' => $o['driver'] ?? '', 'total' => $o['total'], 'thread' => array_slice($o['thread'] ?? [], -30)]);
            exit;
        }
    }
    http_response_code(404); echo json_encode(['ok' => false, 'msg' => 'الطلب غير موجود']); exit;
}

$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data)) { http_response_code(400); echo json_encode(['ok' => false, 'msg' => 'طلب غير صحيح']); exit; }

// رسالة من الزبون للكاشير
if (($data['action'] ?? '') === 'msg') {
    $id = (string)($data['id'] ?? '');
    $text = mb_substr(trim((string)($data['text'] ?? '')), 0, 300);
    if ($text === '') { echo json_encode(['ok' => false, 'msg' => 'اكتب الرسالة']); exit; }
    $orders = load_orders($file); $found = false;
    foreach ($orders as &$o) {
        if ($o['id'] === $id) {
            $o['thread'][] = ['from' => 'customer', 'text' => $text, 'time' => date('H:i')];
            $found = true; break;
        }
    }
    unset($o);
    if (!$found) { echo json_encode(['ok' => false, 'msg' => 'الطلب غير موجود']); exit; }
    save_orders($file, $orders);
    echo json_encode(['ok' => true]); exit;
}

// إنشاء طلب جديد
if (empty($data['items']) || !is_array($data['items'])) { http_response_code(400); echo json_encode(['ok' => false, 'msg' => 'الطلب فاضي']); exit; }
$table = trim((string)($data['table'] ?? ''));
$deliv = null;
if (($data['type'] ?? '') === 'delivery') {
    $nm = mb_substr(trim((string)($data['name'] ?? '')), 0, 60);
    $ph = mb_substr(preg_replace('/[^0-9+]/', '', (string)($data['phone'] ?? '')), 0, 20);
    $ad = mb_substr(trim((string)($data['address'] ?? '')), 0, 200);
    if ($nm === '' || $ph === '' || $ad === '') { http_response_code(400); echo json_encode(['ok' => false, 'msg' => 'اكتب الاسم والجوال والعنوان']); exit; }
    $table = 'توصيل: ' . $nm;
    $latRaw = $data['lat'] ?? null;
    $lngRaw = $data['lng'] ?? null;
    // الموقع اختياري: إذا وافق الزبون ونجح التحديد نحفظه، وإذا لا فالطلب يكمل بالعنوان المكتوب
    $hasGps = is_numeric($latRaw) && is_numeric($lngRaw) && (float)$latRaw >= -90 && (float)$latRaw <= 90 && (float)$lngRaw >= -180 && (float)$lngRaw <= 180;
    $accuracy = max(0, min(100000, (int)($data['accuracy'] ?? 0)));
    $deliv = ['name' => $nm, 'phone' => $ph, 'address' => $ad];
    if ($hasGps) { $deliv += ['lat' => (float)$latRaw, 'lng' => (float)$lngRaw, 'accuracy' => $accuracy, 'location_shared_at' => date('Y-m-d H:i:s')]; }
}
if ($table === '' && !$deliv) { http_response_code(400); echo json_encode(['ok' => false, 'msg' => 'اكتب رقم الطاولة']); exit; }

$new = [];
foreach ($data['items'] as $it) {
    $name = mb_substr(trim((string)($it['name'] ?? '')), 0, 120);
    if ($name === '') continue;
    $new[] = ['name' => $name, 'qty' => max(1, min(50, (int)($it['qty'] ?? 1))), 'price' => (int)($it['price'] ?? 0)];
}
if (!$new) { http_response_code(400); echo json_encode(['ok' => false, 'msg' => 'الطلب فاضي']); exit; }

$orders = load_orders($file);
$merged = false; $orderId = '';
if (!$deliv) {
    foreach ($orders as &$o) {
        if (empty($o['delivery']) && $o['table'] === mb_substr($table, 0, 20) && $o['status'] !== 'closed') {
            foreach ($new as $n) {
                $found = false;
                foreach ($o['items'] as &$x) {
                    if ($x['name'] === $n['name'] && $x['price'] === $n['price']) { $x['qty'] += $n['qty']; $found = true; break; }
                }
                unset($x);
                if (!$found) $o['items'][] = $n;
            }
            $o['total'] = array_sum(array_map(fn($x) => $x['qty'] * $x['price'], $o['items']));
            $o['status'] = 'new'; $o['updated'] = date('H:i'); $o['updated_ts'] = time(); $o['added'] = true;
            $merged = true; $orderId = $o['id']; break;
        }
    }
    unset($o);
}
if (!$merged) {
    $orderId = uniqid('o');
    array_unshift($orders, [
        'id' => $orderId,
        'table' => mb_substr($table, 0, 20),
        'items' => $new,
        'total' => array_sum(array_map(fn($x) => $x['qty'] * $x['price'], $new)),
        'status' => 'new',
        'time' => date('H:i'), 'ts' => time(),
        'updated' => date('H:i'),
        'type' => $deliv ? 'delivery' : 'table',
        'delivery' => $deliv,
        'driver' => '',
        'customer_token' => bin2hex(random_bytes(16)),
        'thread' => [],
        'added' => false,
    ]);
}
$orders = array_slice($orders, 0, 400);
if (!save_orders($file, $orders)) { http_response_code(500); echo json_encode(['ok' => false, 'msg' => 'تعذر الحفظ، حاول مرة ثانية']); exit; }
$tokOut = '';
foreach ($orders as $oo) { if ($oo['id'] === $orderId) { $tokOut = $oo['customer_token'] ?? ''; break; } }
echo json_encode(['ok' => true, 'merged' => $merged, 'id' => $orderId, 'token' => $tokOut]);
