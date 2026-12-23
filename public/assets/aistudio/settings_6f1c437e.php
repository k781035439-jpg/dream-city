<?php
/* إعدادات المنيو (تحتاج تسجيل الدخول من صفحة الإدارة) */
session_start();
if (empty($_SESSION['ok'])) {
    echo '<!DOCTYPE html><html lang="ar" dir="rtl"><meta charset="UTF-8"><body style="font-family:Tahoma;padding:40px;font-size:20px">سجّل الدخول أولاً من <a href="admin.php">صفحة الإدارة</a>.</body></html>';
    exit;
}
$file = __DIR__ . '/settings.json';
$defaults = [
    'restaurant_name' => 'مطاعم دريم سيتي', 'tagline' => 'مذاق ما ينتسي', 'default_theme' => 'auto',
    'show_clock' => true, 'show_offers' => true, 'show_time_offers' => true, 'show_features' => true,
    'show_search' => true, 'show_featured' => true, 'show_ticker' => true, 'show_bubble' => true,
    'show_fab' => true, 'show_cart' => true, 'show_delivery' => true, 'delivery_only' => true,
    'whatsapp' => '',
    'features' => [['title' => 'طعم أصيل', 'text' => 'وصفات تحضر بعناية يومياً'], ['title' => 'طلب من طاولتك', 'text' => 'اختر وأرسل الطلب بدون انتظار'], ['title' => 'أجواء مريحة', 'text' => 'مكان يناسب العائلة والأصدقاء']],
    'offers' => [['title' => 'للعائلات', 'text' => 'وجبات مشكلة تكفي 4 أشخاص']],
    'time_offers' => [['from' => 6, 'to' => 11, 'title' => 'فطور الصباح', 'text' => 'فول وبيض وعصير طازج'], ['from' => 16, 'to' => 19, 'title' => 'عصرية', 'text' => 'قهوة مع حلى اليوم'], ['from' => 19, 'to' => 24, 'title' => 'سهرة', 'text' => 'مشاوي وكنافة بعد العشا']],
    'drivers' => [['name' => 'السائق 1', 'pin' => '1111']],
    'cashier_password_hash' => password_hash('2468', PASSWORD_DEFAULT),
];
$cur = is_file($file) ? (json_decode(file_get_contents($file), true) ?: []) : [];
$S = array_merge($defaults, $cur);
$BOOL = ['show_clock','show_offers','show_time_offers','show_features','show_search','show_featured','show_ticker','show_bubble','show_fab','show_cart','show_delivery','delivery_only'];

function parseLines($txt) {
    $out = [];
    foreach (preg_split('/\r?\n/', (string)$txt) as $l) {
        $p = array_map('trim', explode('|', $l, 2));
        if (count($p) === 2 && $p[0] !== '') $out[] = ['title' => $p[0], 'text' => $p[1]];
    }
    return $out;
}
function parseTime($txt) {
    $out = [];
    foreach (preg_split('/\r?\n/', (string)$txt) as $l) {
        $p = array_map('trim', explode('|', $l, 4));
        if (count($p) === 4) $out[] = ['from' => (int)$p[0], 'to' => (int)$p[1], 'title' => $p[2], 'text' => $p[3]];
    }
    return $out;
}
function parseDrivers($txt) {
    $out = [];
    foreach (preg_split('/\r?\n/', (string)$txt) as $l) {
        $p = array_map('trim', explode('|', $l, 3));
        if (count($p) >= 2 && $p[0] !== '' && $p[1] !== '') $out[] = ['name' => $p[0], 'pin' => $p[1], 'phone' => preg_replace('/[^0-9+]/', '', $p[2] ?? '')];
    }
    return $out;
}

$msg = '';
if (isset($_POST['save'])) {
    $new = $S;
    $new['restaurant_name'] = trim($_POST['restaurant_name'] ?? '') ?: $defaults['restaurant_name'];
    $new['tagline'] = trim($_POST['tagline'] ?? '');
    $new['default_theme'] = in_array($_POST['default_theme'] ?? '', ['auto','theme-day','theme-night','theme-party']) ? $_POST['default_theme'] : 'auto';
    $new['whatsapp'] = preg_replace('/[^0-9]/', '', $_POST['whatsapp'] ?? '');
    foreach ($BOOL as $k) $new[$k] = isset($_POST[$k]);
    $new['features'] = parseLines($_POST['features'] ?? '');
    $new['offers'] = parseLines($_POST['offers'] ?? '');
    $new['time_offers'] = parseTime($_POST['time_offers'] ?? '');
    $new['drivers'] = parseDrivers($_POST['drivers'] ?? '');
    $sLat = trim((string)($_POST['store_lat'] ?? '')); $sLng = trim((string)($_POST['store_lng'] ?? ''));
    $new['store_lat'] = (is_numeric($sLat) && abs((float)$sLat) <= 90) ? (float)$sLat : null;
    $new['store_lng'] = (is_numeric($sLng) && abs((float)$sLng) <= 180) ? (float)$sLng : null;
    $cashierPassword = trim((string)($_POST['cashier_password'] ?? ''));
    if ($cashierPassword !== '') {
        if (strlen($cashierPassword) < 6) {
            header('Location: settings.php?saved=0'); exit;
        }
        $new['cashier_password_hash'] = password_hash($cashierPassword, PASSWORD_DEFAULT);
    }
    $json = json_encode($new, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
    if ($json !== false && file_put_contents($file, $json, LOCK_EX) !== false) {
        header('Location: settings.php?saved=1'); exit;
    }
    header('Location: settings.php?saved=0'); exit;
}
if (isset($_GET['saved'])) {
    $msg = $_GET['saved'] === '1' ? 'تم حفظ الإعدادات ✔ (عدد السائقين: ' . count($S['drivers'] ?? []) . ')' : 'فشل الحفظ: تأكد إن المجلد menu_app يسمح بالكتابة';
}
$featTxt = implode("\n", array_map(fn($f) => $f['title'] . '|' . $f['text'], $S['features']));
$offTxt = implode("\n", array_map(fn($f) => $f['title'] . '|' . $f['text'], $S['offers']));
$timeTxt = implode("\n", array_map(fn($f) => $f['from'] . '|' . $f['to'] . '|' . $f['title'] . '|' . $f['text'], $S['time_offers']));
$drvTxt = implode("\n", array_map(fn($d) => $d['name'] . '|' . $d['pin'] . '|' . ($d['phone'] ?? ''), $S['drivers']));
$e = fn($s) => htmlspecialchars((string)$s, ENT_QUOTES, 'UTF-8');
$chk = fn($k) => !empty($S[$k]) ? 'checked' : '';
$boxes = [
    'show_clock' => 'الساعة والتاريخ', 'show_offers' => 'العروض العامة', 'show_time_offers' => 'العروض حسب الوقت',
    'show_features' => 'المميزات', 'show_search' => 'البحث والفلترة', 'show_featured' => 'الأكثر طلباً',
    'show_ticker' => 'شريط الصور', 'show_bubble' => 'فقاعة المنيو يتحدث', 'show_fab' => 'زر اختار لي',
    'show_cart' => 'السلة والطلب',
];
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>إعدادات المنيو</title>
<style>
  body { margin:0; font-family:Tahoma,Arial,sans-serif; background:#FBF5EC; color:#2B1D12; }
  .wrap { max-width:900px; margin:0 auto; padding:18px; }
  h1 { color:#C2671C; }
  .box { background:#fff; border:1px solid #E0C9A8; border-radius:14px; padding:16px; margin-bottom:16px; }
  .box h2 { font-size:18px; color:#8A4512; margin:0 0 10px; }
  label { display:block; margin:8px 0 4px; }
  input[type=text], select, textarea { width:100%; padding:8px; border:1px solid #D7C2A0; border-radius:8px; font-size:15px; box-sizing:border-box; }
  textarea { min-height:90px; direction:rtl; }
  .grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(220px,1fr)); gap:8px; }
  .chk { background:#FBF5EC; padding:8px 12px; border-radius:10px; display:block; }
  .hint { font-size:13px; color:#6E5A46; margin-top:4px; }
  .btn { background:#C2671C; color:#fff; border:0; padding:12px 24px; border-radius:10px; font-size:16px; cursor:pointer; }
  .btn2 { display:inline-block; margin-left:10px; color:#8A4512; }
  .ok { background:#EEF6E6; padding:10px; border-radius:8px; margin-bottom:12px; font-weight:bold; }
  .bad { background:#FDE7E7; padding:10px; border-radius:8px; margin-bottom:12px; font-weight:bold; color:#9B1C1C; }
</style>
</head>
<body>
<div class="wrap">
  <h1>إعدادات المنيو</h1>
  <?php if ($msg): ?><div class="<?= isset($_GET['saved']) && $_GET['saved'] === '1' ? 'ok' : 'bad' ?>"><?= $e($msg) ?></div><?php endif; ?>
  <form method="post">
    <div class="box">
      <h2>حساب المحاسب</h2>
      <label>كلمة مرور جديدة للمحاسب</label>
      <input type="password" name="cashier_password" minlength="6" autocomplete="new-password" placeholder="اتركها فارغة للإبقاء على كلمة المرور الحالية">
      <div class="hint">كلمة المرور الافتراضية عند أول تشغيل: 2468. غيّرها من هنا قبل استخدام النظام.</div>
    </div>
    <div class="box">
      <h2>حسابات السائقين (كل سطر: الاسم | الرقم السري | الجوال)</h2>
      <div class="hint">مثال: أحمد | 1234 | 967771234567 (الجوال اختياري، كل سائق في سطر)</div>
      <textarea name="drivers"><?= $e($drvTxt) ?></textarea>
      <h2 style="margin-top:14px">موقع المطعم على الخريطة (اختياري)</h2>
      <div class="hint">انسخ الإحداثيات من Google Maps (خط العرض، خط الطول)</div>
      <input type="text" name="store_lat" placeholder="خط العرض مثال 15.36" value="<?= $e($S['store_lat'] ?? '') ?>">
      <input type="text" name="store_lng" placeholder="خط الطول مثال 44.19" value="<?= $e($S['store_lng'] ?? '') ?>">
    </div>

    <div class="box">
      <h2>الطلب والتوصيل</h2>
      <label>رقم واتساب المطعم (بالمفتاح الدولي بدون +، مثال 967xxxxxxxxx)</label>
      <input type="text" name="whatsapp" value="<?= $e($S['whatsapp']) ?>">
      <div class="grid" style="margin-top:8px">
        <label class="chk"><input type="checkbox" name="show_delivery" <?= $chk('show_delivery') ?>> تفعيل طلب التوصيل للبيت</label>
        <label class="chk"><input type="checkbox" name="delivery_only" <?= $chk('delivery_only') ?>> التوصيل فقط (إخفاء خيار الطاولة)</label>
      </div>
    </div>

    <div class="box">
      <h2>الاسم والعبارة</h2>
      <label>اسم المطعم</label>
      <input type="text" name="restaurant_name" value="<?= $e($S['restaurant_name']) ?>">
      <label>العبارة تحت الاسم</label>
      <input type="text" name="tagline" value="<?= $e($S['tagline']) ?>">
      <label>الجو الافتراضي</label>
      <select name="default_theme">
        <?php foreach (['auto' => 'حسب الوقت', 'theme-day' => 'نهاري', 'theme-night' => 'ليلي', 'theme-party' => 'احتفالي'] as $v => $t): ?>
          <option value="<?= $v ?>" <?= $S['default_theme'] === $v ? 'selected' : '' ?>><?= $t ?></option>
        <?php endforeach; ?>
      </select>
    </div>

    <div class="box">
      <h2>إظهار وإخفاء الأجزاء</h2>
      <div class="grid">
        <?php foreach ($boxes as $k => $lbl): ?>
          <label class="chk"><input type="checkbox" name="<?= $k ?>" <?= $chk($k) ?>> <?= $lbl ?></label>
        <?php endforeach; ?>
      </div>
    </div>

    <div class="box">
      <h2>المميزات (كل سطر: العنوان | النص)</h2>
      <textarea name="features"><?= $e($featTxt) ?></textarea>
    </div>

    <div class="box">
      <h2>العروض العامة (كل سطر: العنوان | النص)</h2>
      <textarea name="offers"><?= $e($offTxt) ?></textarea>
    </div>

    <div class="box">
      <h2>العروض حسب الوقت</h2>
      <div class="hint">كل سطر: من ساعة | إلى ساعة | العنوان | النص. مثال: 6 | 11 | فطور | فول وبيض</div>
      <textarea name="time_offers"><?= $e($timeTxt) ?></textarea>
    </div>

    <button class="btn" name="save" value="1">حفظ الإعدادات</button>
    <a class="btn2" href="index.php" target="_blank">فتح المنيو</a>
    <a class="btn2" href="admin.php">الإدارة</a>
  </form>
</div>
</body>
</html>
