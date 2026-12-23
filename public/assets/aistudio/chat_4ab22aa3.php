<?php
/* رسائل الزبون للكاشير/المطبخ والرد عليها */
date_default_timezone_set('Asia/Aden');
header('Content-Type: application/json; charset=UTF-8');
require_once __DIR__ . '/supabase_client.php';
$file = __DIR__ . '/messages.json';
$msgs = is_file($file) ? (json_decode(file_get_contents($file), true) ?: []) : [];
$action = $_GET['action'] ?? '';

// Load orders before location endpoints use them.
$ordFile = __DIR__ . '/orders.json';
$orders = is_file($ordFile) ? (json_decode(file_get_contents($ordFile), true) ?: []) : [];

// Live delivery location: driver updates are accepted only for assigned orders.
if ($action === 'location_update') {
    session_start();
    $d = json_decode(file_get_contents('php://input'), true) ?: [];
    $id = (string)($d['id'] ?? '');
    $lat = filter_var($d['lat'] ?? null, FILTER_VALIDATE_FLOAT);
    $lng = filter_var($d['lng'] ?? null, FILTER_VALIDATE_FLOAT);
    if (empty($_SESSION['driver']) || $lat === false || $lng === false || $lat < -90 || $lat > 90 || $lng < -180 || $lng > 180) {
        http_response_code(403); echo json_encode(['ok'=>false,'msg'=>'غير مصرح أو إحداثيات غير صحيحة']); exit;
    }
    foreach ($orders as &$o) {
        if (($o['id'] ?? '') === $id && ($o['driver'] ?? '') === $_SESSION['driver'] && !empty($o['transferred']) && ($o['status'] ?? '') !== 'closed') {
            $o['driver_location'] = ['lat'=>$lat,'lng'=>$lng,'updated_at'=>time()];
            if (dc_supabase_enabled()) {
                $saved = dc_supabase_save_driver_location($id, (string)$_SESSION['driver'], (float)$lat, (float)$lng);
                if (is_array($saved) && isset($saved['_error'])) {
                    http_response_code(502); echo json_encode(['ok'=>false,'msg'=>'تعذر حفظ الموقع في Supabase','details'=>$saved['_error']]); exit;
                }
            } else {
                file_put_contents($ordFile, json_encode($orders, JSON_UNESCAPED_UNICODE|JSON_PRETTY_PRINT), LOCK_EX);
            }
            echo json_encode(['ok'=>true]); exit;
        }
    }
    unset($o); http_response_code(404); echo json_encode(['ok'=>false]); exit;
}
if ($action === 'location_get') {
    $id = (string)($_GET['id'] ?? '');
    $tok = (string)($_GET['token'] ?? '');
    foreach ($orders as $o) {
        if (($o['id'] ?? '') === $id && !empty($o['customer_token']) && hash_equals((string)$o['customer_token'], $tok)) {
            $loc = $o['driver_location'] ?? null;
            if (dc_supabase_enabled()) {
                $remoteLoc = dc_supabase_get_driver_location($id);
                if (is_array($remoteLoc) && isset($remoteLoc['_error'])) {
                    http_response_code(502); echo json_encode(['ok'=>false,'msg'=>'تعذر جلب موقع السائق من Supabase']); exit;
                }
                if (is_array($remoteLoc)) {
                    $loc = ['lat'=>(float)$remoteLoc['latitude'], 'lng'=>(float)$remoteLoc['longitude'], 'updated_at'=>strtotime($remoteLoc['updated_at']) ?: time()];
                } else { $loc = null; }
            }
            $cfgFile = __DIR__ . '/settings.json';
            $cfg = is_file($cfgFile) ? (json_decode(file_get_contents($cfgFile), true) ?: []) : [];
            $driverPhone = (string)($o['driver_phone'] ?? '');
            foreach (($cfg['drivers'] ?? []) as $dv) {
                if (($dv['name'] ?? '') === ($o['driver'] ?? '')) { $driverPhone = (string)($dv['phone'] ?? $driverPhone); break; }
            }
            echo json_encode(['ok'=>true,'location'=>$loc,'status'=>$o['status']??'new','driver'=>$o['driver']??'','driver_phone'=>$driverPhone,'updated_at'=>$loc['updated_at']??null]); exit;
        }
    }
    http_response_code(403); echo json_encode(['ok'=>false]); exit;
}
$save = fn($m) => file_put_contents($file, json_encode($m, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);

if ($action === 'send') {
    $d = json_decode(file_get_contents('php://input'), true) ?: [];
    $table = mb_substr(trim((string)($d['table'] ?? '')), 0, 20);
    $text = mb_substr(trim((string)($d['text'] ?? '')), 0, 300);
    if ($table === '' || $text === '') { http_response_code(400); echo json_encode(['ok' => false, 'msg' => 'اكتب رقم الطاولة والرسالة']); exit; }
    array_unshift($msgs, ['id' => uniqid('m'), 'table' => $table, 'text' => $text, 'time' => date('H:i'), 'ts' => time(), 'reply' => '', 'reply_time' => '']);
    $msgs = array_slice($msgs, 0, 300);
    $save($msgs);
    echo json_encode(['ok' => true]); exit;
}
if ($action === 'list') {
    $table = trim((string)($_GET['table'] ?? ''));
    $mine = array_values(array_filter($msgs, fn($m) => $m['table'] === $table));
    echo json_encode(['ok' => true, 'messages' => array_slice($mine, 0, 30)]); exit;
}

if ($action === 'order') {
    $id = (string)($_GET['id'] ?? '');
    foreach ($orders as $o) {
        if ($o['id'] === $id) {
            $okTok = !empty($o['customer_token']) && hash_equals((string)$o['customer_token'], (string)($_GET['token'] ?? ''));
            echo json_encode(['ok' => true, 'stage' => $o['status'], 'driver' => $o['driver'] ?? '', 'thread' => $okTok ? ($o['thread'] ?? []) : [], 'time' => $o['time'] ?? '', 'canChat' => $okTok]); exit;
        }
    }
    echo json_encode(['ok' => false]); exit;
}
if ($action === 'find') {
    $ph = preg_replace('/[^0-9]/', '', (string)($_GET['phone'] ?? ''));
    if (strlen($ph) < 6) { echo json_encode(['ok' => false, 'msg' => 'اكتب رقم جوال صحيح']); exit; }
    $found = []; $tokens = [];
    foreach ($orders as $o) {
        $op = preg_replace('/[^0-9]/', '', (string)($o['delivery']['phone'] ?? ''));
        if ($op !== '' && substr($op, -8) === substr($ph, -8)) { $found[] = $o['id']; $tokens[$o['id']] = $o['customer_token'] ?? ''; }
    }
    $found = array_slice($found, 0, 10);
    echo json_encode(['ok' => true, 'ids' => $found, 'tokens' => array_intersect_key($tokens, array_flip($found))]); exit;
}
if ($action === 'customer_reply') {
    $d = json_decode(file_get_contents('php://input'), true) ?: [];
    $text = mb_substr(trim((string)($d['text'] ?? '')), 0, 300);
    $id = (string)($d['id'] ?? '');
    if ($text === '') { http_response_code(400); echo json_encode(['ok' => false]); exit; }
    $tok = (string)($d['token'] ?? '');
    $authed = false;
    foreach ($orders as $oo) { if ($oo['id'] === $id && !empty($oo['customer_token']) && hash_equals((string)$oo['customer_token'], $tok)) $authed = true; }
    if (!$authed) { http_response_code(403); echo json_encode(['ok' => false, 'msg' => 'غير مصرح']); exit; }
    foreach ($orders as &$o) {
        if ($o['id'] === $id) {
            $o['thread'] = $o['thread'] ?? [];
            $o['thread'][] = ['from' => 'customer', 'text' => $text, 'time' => date('H:i'), 'ch' => ((($d['to'] ?? '') === 'driver') ? 'cd' : 'cc')];
            $o['thread'] = array_slice($o['thread'], -50);
        }
    }
    unset($o);
    file_put_contents($ordFile, json_encode($orders, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    echo json_encode(['ok' => true]); exit;
}

http_response_code(400); echo json_encode(['ok' => false]);
