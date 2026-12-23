<?php
/* صفحة السائق: يختار اسمه ويشوف طلباته ويحدّث الحالة */
date_default_timezone_set('Asia/Aden');
session_start();
const DRIVER_PASSWORD = 'CHANGE_DRIVER_2345';   // غيّرها قبل الرفع
$file = __DIR__ . '/orders.json';
$setFile = __DIR__ . '/settings.json';
$cfg = is_file($setFile) ? (json_decode(file_get_contents($setFile), true) ?: []) : [];
$drivers = $cfg['drivers'] ?? [];
$msg = '';
if (isset($_POST['login'])) {
    if (hash_equals(DRIVER_PASSWORD, $_POST['password'] ?? '')) $_SESSION['driver_ok'] = true;
    else $msg = 'كلمة المرور غلط';
}
if (isset($_POST['pick']) && !empty($_SESSION['driver_ok'])) {
    if (in_array($_POST['pick'], $drivers, true)) $_SESSION['driver_name'] = $_POST['pick'];
}
if (isset($_GET['logout'])) { session_destroy(); header('Location: drivers.php'); exit; }
$ok = !empty($_SESSION['driver_ok']);
$me = $_SESSION['driver_name'] ?? '';

function load_o($f) { return is_file($f) ? (json_decode(file_get_contents($f), true) ?: []) : []; }
if ($ok && $me !== '' && isset($_GET['act'], $_GET['id'])) {
    $orders = load_o($file);
    $labels = ['out' => 'السائق في الطريق', 'closed' => 'تم التوصيل'];
    foreach ($orders as &$o) {
        if ($o['id'] !== $_GET['id'] || ($o['driver'] ?? '') !== $me) continue;
        if ($_GET['act'] === 'out') $o['status'] = 'out';
        if ($_GET['act'] === 'closed') { $o['status'] = 'closed'; $o['closed_at'] = date('H:i'); }
        if (isset($labels[$o['status']])) $o['thread'][] = ['from' => 'cashier', 'text' => 'الحالة: ' . $labels[$o['status']], 'time' => date('H:i')];
    }
    unset($o);
    file_put_contents($file, json_encode($orders, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    header('Location: drivers.php'); exit;
}
$list = ($ok && $me !== '') ? array_values(array_filter(load_o($file), fn($o) => ($o['type'] ?? '') === 'delivery' && ($o['driver'] ?? '') === $me && $o['status'] !== 'closed')) : [];
$e = fn($s) => htmlspecialchars((string)$s, ENT_QUOTES, 'UTF-8');
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="refresh" content="20">
<title>صفحة السائق - دريم سيتي</title>
<style>
  * { box-sizing:border-box; }
  body { margin:0; font-family:Tahoma,Arial,sans-serif; background:#1A120D; color:#FBF5EC; font-size:18px; }
  .top { display:flex; justify-content:space-between; align-items:center; padding:12px 16px; background:#241913; border-bottom:2px solid #E0A458; }
  .top h1 { margin:0; font-size:21px; color:#F6D9A8; }
  .box { max-width:420px; margin:40px auto; padding:22px; background:#241913; border:1px solid #E0A458; border-radius:14px; }
  .box input, .box select { width:100%; padding:12px; border-radius:8px; border:0; font-size:18px; margin-bottom:12px; }
  .btn { display:inline-block; padding:12px 16px; border-radius:10px; text-decoration:none; color:#1A120D; background:#E0A458; font-weight:bold; border:0; font-size:17px; cursor:pointer; }
  .btn.g { background:#9DB58A; } .btn.o { background:#7A1E33; color:#FBF5EC; }
  .grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(300px,1fr)); gap:14px; padding:14px; }
  .card { background:#241913; border:2px solid #E0A458; border-radius:16px; padding:16px; }
  .name { font-size:22px; font-weight:bold; color:#F6D9A8; }
  .row { display:flex; justify-content:space-between; padding:5px 0; border-bottom:1px dotted #5C3A24; }
  .acts { display:flex; gap:8px; flex-wrap:wrap; margin-top:12px; }
  .msg { color:#F08A6B; text-align:center; }
  .empty { padding:30px; text-align:center; color:#BFAE97; }
</style>
</head>
<body>
<?php if (!$ok): ?>
  <div class="box">
    <h2 style="color:#F6D9A8;margin-top:0">دخول السائق</h2>
    <?php if ($msg): ?><p class="msg"><?= $e($msg) ?></p><?php endif; ?>
    <form method="post">
      <input type="password" name="password" placeholder="كلمة مرور السائقين" required>
      <button class="btn" name="login" value="1">دخول</button>
    </form>
  </div>
<?php elseif ($me === ''): ?>
  <div class="box">
    <h2 style="color:#F6D9A8;margin-top:0">اختر اسمك</h2>
    <?php if (!$drivers): ?><p class="msg">ما فيه سائقين مضافين بعد.</p><?php endif; ?>
    <form method="post">
      <select name="pick" required>
        <option value="">— اختر —</option>
        <?php foreach ($drivers as $dn): ?><option value="<?= $e($dn) ?>"><?= $e($dn) ?></option><?php endforeach; ?>
      </select>
      <button class="btn" type="submit">متابعة</button>
    </form>
  </div>
<?php else: ?>
  <div class="top">
    <h1>طلبات <?= $e($me) ?> (<?= count($list) ?>)</h1>
    <a class="btn o" href="?logout=1">خروج</a>
  </div>
  <?php if (!$list): ?><div class="empty">ما فيه طلبات مسندة لك الحين. الصفحة تتحدث كل 20 ثانية.</div><?php endif; ?>
  <div class="grid">
  <?php foreach ($list as $o): $d = $o['delivery'] ?? []; $tel = preg_replace('/[^0-9+]/', '', $d['phone'] ?? ''); $map = 'https://www.google.com/maps/search/?api=1&query=' . urlencode($d['address'] ?? ''); ?>
    <div class="card">
      <div class="name"><?= $e($d['name'] ?? '') ?></div>
      <div style="margin:8px 0">📍 <?= $e($d['address'] ?? '') ?></div>
      <div class="row"><span>الجوال</span><span style="direction:ltr"><?= $e($d['phone'] ?? '') ?></span></div>
      <?php foreach ($o['items'] as $it): ?><div class="row"><span><?= $e($it['name']) ?></span><span>× <?= (int)$it['qty'] ?></span></div><?php endforeach; ?>
      <div class="row" style="font-weight:bold;color:#9DB58A"><span>المجموع</span><span><?= number_format((int)$o['total']) ?> YR</span></div>
      <div class="acts">
        <a class="btn" href="<?= $e($map) ?>" target="_blank">الخريطة</a>
        <?php if ($tel): ?><a class="btn g" href="tel:<?= $e($tel) ?>">اتصال</a><?php endif; ?>
        <?php if ($o['status'] !== 'out'): ?><a class="btn" href="?act=out&id=<?= urlencode($o['id']) ?>">خرجت للتوصيل</a><?php endif; ?>
        <a class="btn g" href="?act=closed&id=<?= urlencode($o['id']) ?>" onclick="return confirm('تم التوصيل؟')">تم التوصيل ✔</a>
      </div>
    </div>
  <?php endforeach; ?>
  </div>
<?php endif; ?>
</body>
</html>
