<?php
/* صفحة متابعة الطلب للزبون: محادثتان منفصلتان (المحاسب، والسائق) */
date_default_timezone_set('Asia/Aden');
$file = __DIR__ . '/orders.json';
$orders = is_file($file) ? (json_decode(file_get_contents($file), true) ?: []) : [];
$e = fn($s) => htmlspecialchars((string)$s, ENT_QUOTES, 'UTF-8');
$stage = ['new' => 'تم استلام طلبك', 'received' => 'وصل الطلب للمحاسب', 'preparing' => 'طلبك يتجهز', 'out' => 'الطلب في الطريق إليك', 'closed' => 'تم التسليم'];

// رد الزبون: القناة تتحدد حسب المستلم (المحاسب أو السائق)
if (isset($_POST['reply'], $_POST['id'], $_POST['t'])) {
    $txt = mb_substr(trim((string)$_POST['reply']), 0, 300);
    $ch = (($_POST['to'] ?? '') === 'driver') ? 'cd' : 'cc';
    foreach ($orders as &$o) {
        if ($o['id'] === $_POST['id'] && !empty($o['customer_token']) && hash_equals($o['customer_token'], (string)$_POST['t']) && $txt !== '') {
            $o['thread'] = $o['thread'] ?? [];
            $o['thread'][] = ['from' => 'customer', 'text' => $txt, 'time' => date('H:i'), 'ch' => $ch];
            $o['thread'] = array_slice($o['thread'], -80);
        }
    }
    unset($o);
    file_put_contents($file, json_encode($orders, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    header('Location: track.php?id=' . urlencode($_POST['id']) . '&t=' . urlencode($_POST['t']) . '#' . ($ch === 'cd' ? 'driverchat' : 'cashierchat')); exit;
}

$view = null;
if (isset($_GET['id'], $_GET['t'])) {
    foreach ($orders as $o) {
        if ($o['id'] === $_GET['id'] && !empty($o['customer_token']) && hash_equals($o['customer_token'], (string)$_GET['t'])) $view = $o;
    }
}
$list = [];
if (isset($_GET['phone'])) {
    $ph = preg_replace('/[^0-9]/', '', (string)$_GET['phone']);
    if (strlen($ph) >= 6) foreach ($orders as $o) {
        $op = preg_replace('/[^0-9]/', '', (string)($o['delivery']['phone'] ?? ''));
        if ($op !== '' && substr($op, -8) === substr($ph, -8)) $list[] = $o;
    }
    $list = array_slice(array_reverse($list), 0, 10);
}
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<title>متابعة طلبي - دريم سيتي</title>
<style>
  *{box-sizing:border-box;-webkit-text-size-adjust:100%}
  body { margin:0; font-family:Tahoma,Arial,sans-serif; background:#0B120F; color:#FBF4E4; padding:16px; overflow-x:hidden; }
  h1 { color:#F1DEB5; font-size:22px; margin:0 0 10px; }
  h2 { color:#F1DEB5; font-size:17px; margin:0 0 8px; }
  .box { background:#14201b; border:1px solid #D9B87C; border-radius:14px; padding:14px; margin-bottom:14px; }
  input { width:100%; padding:12px; border-radius:10px; border:1px solid #D9B87C; background:#0B120F; color:#FBF4E4; font-size:16px; }
  .btn { display:inline-block; background:#D9B87C; color:#0B120F; border:0; padding:12px 16px; border-radius:10px; font-size:16px; font-weight:bold; text-decoration:none; margin-top:8px; cursor:pointer; }
  .m { background:#1f2e27; border-radius:10px; padding:8px 10px; margin:6px 0; }
  .me { background:#2a3d33; }
  .small { color:#9db58a; font-size:13px; }
  .muted { color:#9db58a; font-size:14px; }
  a { color:#F1DEB5; }
  form.rf { display:flex; gap:6px; margin-top:8px; }
  form.rf input { flex:1; }
  form.rf .btn { margin:0; }
</style>
</head>
<body>
<h1>متابعة طلبي</h1>

<div class="box">
  <form method="get">
    <input type="tel" name="phone" inputmode="tel" placeholder="رقم جوالك (لو الطلب من جهاز ثاني)" value="<?= $e($_GET['phone'] ?? '') ?>">
    <button class="btn" type="submit">بحث</button>
  </form>
</div>

<?php if (isset($_GET['phone']) && !$list): ?>
  <div class="box">ما لقينا طلبات بهالرقم.</div>
<?php endif; ?>

<?php foreach ($list as $o): ?>
  <div class="box">
    <div>طلب <?= $e($o['time'] ?? '') ?> · <?= $e($stage[$o['status']] ?? $o['status']) ?></div>
    <a class="btn" href="track.php?id=<?= urlencode($o['id']) ?>&t=<?= urlencode($o['customer_token'] ?? '') ?>">فتح الطلب</a>
  </div>
<?php endforeach; ?>

<?php if ($view):
  $o = $view;
  $thread = $o['thread'] ?? [];
  $chCashier = array_values(array_filter($thread, fn($m) => !in_array(($m['ch'] ?? 'cc'), ['cd','dc'], true)));
  $chDriver  = array_values(array_filter($thread, fn($m) => ($m['ch'] ?? '') === 'cd'));
  $tok = $_GET['t'];
  $lab = ['cashier' => 'المحاسب', 'driver' => 'السائق', 'system' => '•', 'customer' => 'أنت'];
?>
  <div class="box">
    <div>الحالة: <b><?= $e($stage[$o['status']] ?? $o['status']) ?></b></div>
    <?php if (!empty($o['driver'])): ?><div class="small">السائق: <?= $e($o['driver']) ?></div><?php endif; ?>
    <?php foreach (($o['items'] ?? []) as $it): ?><div>• <?= $e($it['name']) ?> × <?= (int)($it['qty'] ?? 1) ?></div><?php endforeach; ?>
    <div>المجموع: <b><?= number_format((int)$o['total'] + (int)($o['fee'] ?? 0)) ?> YR</b></div>
  </div>


  <?php if (($o['type'] ?? '') === 'delivery' && !empty($o['driver'])): ?>
  <div class="box" id="liveTracking">
    <h2>📍 متابعة السائق على الخريطة</h2>
    <div id="driverInfo" class="small">السائق: <?= $e($o['driver']) ?> · يتم تحديث الموقع عند مشاركة السائق له</div>
    <div id="driverPhone" class="small"></div>
    <div id="liveMap" style="height:300px;border-radius:12px;margin-top:10px;background:#26352e"></div>
    <div id="eta" class="small" style="margin-top:8px">بانتظار موقع السائق…</div>
    <div class="small" style="margin-top:6px">مراحل الطلب:</div>
    <div id="orderStages" style="display:flex;gap:6px;flex-wrap:wrap;margin-top:7px">
      <?php foreach (['received'=>'استلام الطلب','preparing'=>'التجهيز','out'=>'في الطريق','closed'=>'تم التسليم'] as $k=>$v): ?>
      <span data-stage="<?= $e($k) ?>" style="border:1px solid #9db58a;border-radius:20px;padding:6px 9px;font-size:12px"><?= $e($v) ?></span>
      <?php endforeach; ?>
    </div>
  </div>
  <?php endif; ?>

  <div class="box" id="cashierchat">
    <h2>💬 محادثة المحاسب</h2>
    <?php if (!$chCashier): ?><div class="muted">ما فيه رسائل بعد</div><?php endif; ?>
    <?php foreach ($chCashier as $m): ?>
      <div class="m <?= ($m['from'] ?? '') === 'customer' ? 'me' : '' ?>"><b><?= $e($lab[$m['from'] ?? ''] ?? '') ?>:</b> <?= $e($m['text'] ?? '') ?> <span class="small"><?= $e($m['time'] ?? '') ?></span></div>
    <?php endforeach; ?>
    <form method="post" class="rf">
      <input type="hidden" name="id" value="<?= $e($o['id']) ?>">
      <input type="hidden" name="t" value="<?= $e($tok) ?>">
      <input type="hidden" name="to" value="cashier">
      <input type="text" name="reply" placeholder="اكتب للمحاسب" required maxlength="300">
      <button class="btn" type="submit">أرسل</button>
    </form>
  </div>

  <?php if (!empty($o['driver'])): ?>
  <div class="box" id="driverchat">
    <h2>🛵 محادثة السائق</h2>
    <?php if (!$chDriver): ?><div class="muted">ما فيه رسائل بعد</div><?php endif; ?>
    <?php foreach ($chDriver as $m): ?>
      <div class="m <?= ($m['from'] ?? '') === 'customer' ? 'me' : '' ?>"><b><?= $e($lab[$m['from'] ?? ''] ?? '') ?>:</b> <?= $e($m['text'] ?? '') ?> <span class="small"><?= $e($m['time'] ?? '') ?></span></div>
    <?php endforeach; ?>
    <form method="post" class="rf">
      <input type="hidden" name="id" value="<?= $e($o['id']) ?>">
      <input type="hidden" name="t" value="<?= $e($tok) ?>">
      <input type="hidden" name="to" value="driver">
      <input type="text" name="reply" placeholder="اكتب للسائق" required maxlength="300">
      <button class="btn" type="submit">أرسل</button>
    </form>
  </div>
  <?php endif; ?>
<?php endif; ?>

<script>
  // تحديث الصفحة كل 15 ثانية، إلا إذا كنت تكتب
  setInterval(function () {
    var a = document.activeElement;
    var typing = a && a.tagName === 'INPUT' && a.type !== 'hidden' && a.value.trim() !== '';
    if (!typing) location.reload();
  }, 15000);
</script>

<?php
  $__lf = is_file(__DIR__ . '/driver_locs.json') ? (json_decode(file_get_contents(__DIR__ . '/driver_locs.json'), true) ?: []) : [];
  $__dl = ($view && isset($__lf[(string)$view['id']])) ? $__lf[(string)$view['id']] : null;
  $__drv = ($__dl && (time() - (int)$__dl['time']) < 900) ? ['lat' => (float)$__dl['lat'], 'lng' => (float)$__dl['lng']] : null;
?>
<script>window.__DRV = <?= json_encode($__drv) ?>;</script>
<?php
  $__stg = ['new'=>'استلام الطلب','received'=>'تم التجهيز','preparing'=>'تم التجهيز','out'=>'في الطريق','closed'=>'تم التسليم'];
  $__cur = (string)($o['status'] ?? 'new');
  $__step = in_array($__cur, ['received','preparing'], true) ? 1 : ($__cur === 'out' ? 2 : ($__cur === 'closed' ? 4 : 0));
  $__cust = (!empty($o['delivery']['lat']) && !empty($o['delivery']['lng'])) ? [(float)$o['delivery']['lat'], (float)$o['delivery']['lng']] : null;
  $__scfg = is_file(__DIR__ . '/settings.json') ? (json_decode(file_get_contents(__DIR__ . '/settings.json'), true) ?: []) : [];
  $__store = (isset($__scfg['store_lat'], $__scfg['store_lng']) && is_numeric($__scfg['store_lat']) && is_numeric($__scfg['store_lng'])) ? [(float)$__scfg['store_lat'], (float)$__scfg['store_lng']] : null;
?>
  <div class="box trk" id="liveTracking">
    <div class="trk-head"><span>متابعة طلبك</span><span class="trk-no">#<?= $e(substr((string)$o['id'], -4)) ?></span></div>
    <div id="liveMap" class="trk-map"></div>
    <div class="trk-eta"><div>الوقت المتوقع للوصول</div><b id="eta">بانتظار موقع السائق…</b></div>
    <div class="trk-steps">
      <?php foreach (['تم التجهيز','في الطريق','قيد التسليم','تم التسليم'] as $k => $lbl): $st = $k < $__step ? 'done' : ($k === $__step - 1 || ($k===1 && $__step===2) ? 'active' : ''); ?>
        <div class="trk-st <?= $st ?>"><i><?= $st === 'done' ? '✓' : ($k+1) ?></i><span><?= $lbl ?></span></div>
      <?php endforeach; ?>
    </div>
    <div class="trk-driver"><span>السائق: <b><?= $e($o['driver']) ?></b></span>
      <?php $__dp = ''; foreach (($__scfg['drivers'] ?? []) as $__dv) { if (($__dv['name'] ?? '') === ($o['driver'] ?? '')) $__dp = preg_replace('/[^0-9+]/', '', $__dv['phone'] ?? ''); } ?>
      <?php if ($__dp): ?><a class="btn" href="tel:<?= $e($__dp) ?>" style="margin:0">اتصال</a><?php endif; ?></div>
  </div>
  <style>
    .trk { padding:0; overflow:hidden; }
    .trk-head { display:flex; justify-content:space-between; align-items:center; padding:12px 14px; background:#14201b; font-weight:700; color:#F1DEB5; }
    .trk-no { font-size:13px; border:1px solid #D9B87C; border-radius:20px; padding:2px 10px; }
    .trk-map { height:260px; background:#26352e; }
    .trk-eta { display:flex; justify-content:space-between; align-items:center; padding:10px 14px; font-size:14px; }
    .trk-eta b { font-size:20px; color:#F1DEB5; }
    .trk-steps { display:flex; justify-content:space-between; padding:12px 8px; gap:4px; }
    .trk-st { flex:1; text-align:center; font-size:12px; color:#9db58a; }
    .trk-st i { display:inline-grid; place-items:center; width:28px; height:28px; border-radius:50%; background:#2d3d36; font-style:normal; color:#fff; margin-bottom:4px; }
    .trk-st.done i { background:#4caf50; }
    .trk-st.active i { background:#2b7bd6; box-shadow:0 0 0 6px rgba(43,123,214,.25); }
    .trk-st.active span { color:#fff; font-weight:700; }
    .trk-driver { display:flex; justify-content:space-between; align-items:center; padding:10px 14px; background:#1f2e27; }
    .leaflet-tooltip.drvtip { font-family:inherit; text-align:center; }
  </style>
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <script>
  (function(){
    const cust = <?= json_encode($__cust) ?>;
    const store = <?= json_encode($__store) ?>;
    const drv = <?= json_encode($__drv ?? null) ?>;
    const driverName = <?= json_encode((string)($o['driver'] ?? '')) ?>;
    const center = drv ? [drv.lat, drv.lng] : (cust || store || [15.3694, 44.1910]);
    const map = L.map('liveMap', {zoomControl:true}).setView(center, cust || drv ? 14 : 12);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {maxZoom:19, attribution:'© OpenStreetMap'}).addTo(map);
    const pin = (color, label) => L.divIcon({className:'', html:`<div style="background:${color};color:#fff;border-radius:50% 50% 50% 0;width:34px;height:34px;transform:rotate(-45deg);border:3px solid #fff;box-shadow:0 3px 8px rgba(0,0,0,.4)"></div>`, iconSize:[34,34], iconAnchor:[17,34]});
    const pts = [];
    if (store) { L.marker(store, {icon: pin('#d7342a')}).addTo(map).bindTooltip('المتجر', {permanent:true, direction:'top'}); pts.push(store); }
    if (cust) { L.marker(cust, {icon: pin('#2b7bd6')}).addTo(map).bindTooltip('موقعك', {permanent:true, direction:'top'}); pts.push(cust); }
    let drvMarker = null, line = null;
    function placeDriver(lat, lng) {
      const ll = [lat, lng];
      if (!drvMarker) {
        drvMarker = L.marker(ll, {icon: L.divIcon({className:'', html:'<div style="font-size:30px;line-height:30px">🛵</div>', iconSize:[30,30], iconAnchor:[15,15]})}).addTo(map);
      } else drvMarker.setLatLng(ll);
      drvMarker.bindTooltip(`<b>السائق الآن هنا</b><br>${driverName}`, {permanent:true, direction:'top', className:'drvtip'});
      if (cust) {
        if (line) map.removeLayer(line);
        line = L.polyline([ll, cust], {color:'#2b7bd6', weight:5, opacity:.8, dashArray:'1 0'}).addTo(map);
        const km = map.distance(ll, cust) / 1000;
        const mins = Math.max(1, Math.round((km / 25) * 60));
        document.getElementById('eta').textContent = mins + ' دقيقة';
        map.fitBounds(L.latLngBounds([ll, cust]).pad(0.3));
      }
    }
    if (drv) placeDriver(drv.lat, drv.lng);
    else document.getElementById('eta').textContent = 'بانتظار موقع السائق';
    if (cust && !drv) map.setView(cust, 14);
  })();
  </script>

</body>
</html>
