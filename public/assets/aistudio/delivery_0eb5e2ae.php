<?php
/* لوحة متابعة المحاسب: مراحل الطلبات وعهدة السائقين */
date_default_timezone_set('Asia/Aden');
session_start();
$file = __DIR__ . '/orders.json';
$cfg = is_file(__DIR__ . '/settings.json') ? (json_decode(file_get_contents(__DIR__ . '/settings.json'), true) ?: []) : [];
$drivers = $cfg['drivers'] ?? [];
$msg = '';
$e = fn($v) => htmlspecialchars((string)$v, ENT_QUOTES, 'UTF-8');
function delivery_load($f) { return is_file($f) ? (json_decode(file_get_contents($f), true) ?: []) : []; }
function delivery_save($f, $a) { return file_put_contents($f, json_encode($a, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX) !== false; }
if (isset($_POST['login'])) {
    $storedHash = (string)($cfg['cashier_password_hash'] ?? '');
    $valid = $storedHash !== '' ? password_verify((string)($_POST['password'] ?? ''), $storedHash) : hash_equals('2468', (string)($_POST['password'] ?? ''));
    if ($valid) { session_regenerate_id(true); $_SESSION['delivery_ok'] = true; }
    else $msg = 'كلمة المرور غير صحيحة';
}
if (isset($_GET['logout'])) { unset($_SESSION['delivery_ok']); header('Location: delivery.php'); exit; }
$ok = !empty($_SESSION['delivery_ok']);
$orders = $ok ? delivery_load($file) : [];
$flash = '';
if ($ok) {
    $changed = false;
    if (isset($_GET['act'], $_GET['id'])) {
        foreach ($orders as &$o) {
            if (($o['id'] ?? '') !== $_GET['id'] || ($o['type'] ?? '') !== 'delivery') continue;
            if ($_GET['act'] === 'stage' && in_array($_GET['s'] ?? '', ['received','preparing','out','closed'], true)) {
                $o['status'] = $_GET['s']; $o['stage_time'] = date('H:i'); $changed = true;
                $auto = ['received'=>'تم استلام طلبك من المحاسب','preparing'=>'طلبك يتجهز الآن','out'=>'الطلب خرج للتوصيل إليك','closed'=>'تم تسليم طلبك، شكراً لكم'];
                $o['thread'] = $o['thread'] ?? []; $o['thread'][] = ['from'=>'system','text'=>$auto[$_GET['s']],'time'=>date('H:i'),'ch'=>'cc'];
            }
            if ($_GET['act'] === 'driver') {
                $names = array_map(fn($d) => (string)($d['name'] ?? ''), $drivers);
                $o['driver'] = in_array($_GET['d'] ?? '', $names, true) ? $_GET['d'] : '';
                $changed = true;
            }
        }
        unset($o);
    }
    if (isset($_POST['fin_id'])) {
        foreach ($orders as &$o) if (($o['id'] ?? '') === $_POST['fin_id']) {
            $o['invoice'] = mb_substr(trim((string)($_POST['invoice'] ?? '')), 0, 30);
            $o['fee'] = max(0, (int)preg_replace('/[^0-9]/', '', (string)($_POST['fee'] ?? '0')));
            $changed = true;
        }
        unset($o);
    }
    if (isset($_POST['transfer_id'])) {
        foreach ($orders as &$o) if (($o['id'] ?? '') === $_POST['transfer_id'] && ($o['type'] ?? '') === 'delivery') {
            $chosenDriver = trim((string)($_POST['driver_name'] ?? ''));
            $driverNames = array_map(fn($d) => (string)($d['name'] ?? ''), $drivers);
            $invoice = mb_substr(trim((string)($_POST['invoice'] ?? '')), 0, 30);
            $fee = max(0, (int)preg_replace('/[^0-9]/', '', (string)($_POST['fee'] ?? '0')));
            if (!in_array($chosenDriver, $driverNames, true) || $invoice === '') {
                $flash = 'اختر السائق واكتب رقم الفاتورة، ثم اضغط تحويل الطلب.';
            } elseif (!empty($o['transferred'])) {
                $flash = 'هذا الطلب محوّل بالفعل إلى السائق ' . (string)($o['driver'] ?? '') . '.';
            } else {
                $o['driver'] = $chosenDriver;
                $o['invoice'] = $invoice;
                $o['fee'] = $fee;
                $o['transferred'] = true;
                $o['transfer_time'] = date('H:i');
                $o['driver_ack'] = false;
                $o['thread'] = $o['thread'] ?? [];
                $o['thread'][] = ['from'=>'system','text'=>'تم تحويل الطلب للسائق ' . $chosenDriver,'time'=>date('H:i'),'ch'=>'cc'];
                $changed = true;
                $flash = 'تم تحويل الطلب بنجاح إلى ' . $chosenDriver . '.';
            }
        }
        unset($o);
    }
    if (isset($_POST['cash_id'])) {
        $receivedNow = max(0, (int)preg_replace('/[^0-9]/', '', strtr((string)($_POST['cash_amount'] ?? '0'), ['٠'=>'0','١'=>'1','٢'=>'2','٣'=>'3','٤'=>'4','٥'=>'5','٦'=>'6','٧'=>'7','٨'=>'8','٩'=>'9','۰'=>'0','۱'=>'1','۲'=>'2','۳'=>'3','۴'=>'4','۵'=>'5','۶'=>'6','۷'=>'7','۸'=>'8','۹'=>'9'])));
        foreach ($orders as &$o) if (($o['id'] ?? '') === $_POST['cash_id']) {
            $collected = max(0, (int)($o['driver_collected'] ?? 0));
            $already = max(0, (int)($o['cashier_received'] ?? 0));
            $remaining = max(0, $collected - $already);
            if ($receivedNow > 0 && $receivedNow <= $remaining) {
                $o['cashier_received'] = $already + $receivedNow;
                $o['cashier_received_at'] = date('Y-m-d H:i:s');
                $o['thread'] = $o['thread'] ?? []; $o['thread'][] = ['from'=>'system','text'=>'تم تسجيل استلام المحاسب مبلغ ' . number_format($receivedNow) . ' ريال من عهدة السائق','time'=>date('H:i'),'ch'=>'cc'];
                $changed = true;
            } else $flash = 'راجع المبلغ: يجب أن يكون أكبر من صفر ولا يتجاوز المتبقي على السائق.';
        }
        unset($o);
    }
    if (isset($_POST['reply_id'], $_POST['reply_text'])) {
        $txt = mb_substr(trim((string)$_POST['reply_text']), 0, 300);
        foreach ($orders as &$o) if (($o['id'] ?? '') === $_POST['reply_id'] && $txt !== '') { $o['thread'] = $o['thread'] ?? []; $o['thread'][] = ['from'=>'cashier','text'=>$txt,'time'=>date('H:i'),'ch'=>((($_POST['reply_ch']??'')==='driver')?'dc':'cc')]; $changed = true; }
        unset($o);
    }
    if ($changed) delivery_save($file, $orders);
    if (isset($_GET['act']) || isset($_POST['fin_id']) || isset($_POST['transfer_id']) || isset($_POST['cash_id']) || isset($_POST['reply_id'])) {
        if ($flash !== '') $_SESSION['delivery_flash'] = $flash;
        header('Location: delivery.php'); exit;
    }
}
if (!empty($_SESSION['delivery_flash'])) { $flash = $_SESSION['delivery_flash']; unset($_SESSION['delivery_flash']); }
$all = array_values(array_filter($orders, fn($o) => ($o['type'] ?? '') === 'delivery'));
$active = array_values(array_filter($all, fn($o) => ($o['status'] ?? '') !== 'closed'));
$pendingCash = array_values(array_filter($all, fn($o) => max(0,(int)($o['driver_collected'] ?? 0) - (int)($o['cashier_received'] ?? 0)) > 0));
$view = $_GET['view'] ?? 'active';
$list = $view === 'cash' ? $pendingCash : ($view === 'all' ? $all : $active);
$stages = ['new'=>'جديد','received'=>'وصل للمحاسب','preparing'=>'قيد التحضير','out'=>'في الطريق','closed'=>'تم التوصيل'];
$counts = ['new'=>0,'received'=>0,'preparing'=>0,'out'=>0,'closed'=>0];
foreach ($all as $o) { $s=$o['status'] ?? 'new'; if (isset($counts[$s])) $counts[$s]++; }
$totalCollected = array_sum(array_map(fn($o)=>(int)($o['driver_collected'] ?? 0),$all));
$totalReceived = array_sum(array_map(fn($o)=>(int)($o['cashier_received'] ?? 0),$all));
$totalDue = max(0,$totalCollected-$totalReceived);
?>
<!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no"><meta http-equiv="refresh" content="12"><title>متابعة التوصيل - دريم سيتي</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#17100d;color:#f8f1e8;font-family:Tahoma,Arial,sans-serif}.top{background:#241913;border-bottom:2px solid #d9a45c;padding:15px 18px;display:flex;justify-content:space-between;align-items:center;gap:10px;position:sticky;top:0;z-index:5}.top h1{margin:0;color:#f4d7a6;font-size:21px}.wrap{max-width:1500px;margin:auto;padding:14px}.btn{display:inline-block;border:0;border-radius:9px;padding:9px 12px;background:#d9a45c;color:#21150f;text-decoration:none;font-weight:bold;font-size:14px;cursor:pointer;margin:3px}.btn.green{background:#9bb68c}.btn.red{background:#7a1e33;color:white}.btn.dark{background:#443126;color:#f4d7a6}.stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:10px;margin-bottom:14px}.stat,.card,.login{background:#251a14;border:1px solid #65452d;border-radius:13px;padding:13px}.stat small{color:#c9b59e}.stat b{display:block;color:#f4d7a6;font-size:25px;margin-top:5px}.tabs{display:flex;gap:6px;flex-wrap:wrap;margin:12px 0}.tabs a{padding:9px 13px;border-radius:9px;background:#33241b;color:#f7e6ca;text-decoration:none}.tabs a.on{background:#d9a45c;color:#21150f;font-weight:bold}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(310px,1fr));gap:12px}.card{border-top:3px solid #d9a45c}.card h3{margin:5px 0;color:#f4d7a6;font-size:20px}.muted{color:#c3b09a;font-size:13px}.line{display:flex;justify-content:space-between;gap:8px;padding:6px 0;border-bottom:1px dotted #5b3c29}.pill{display:inline-block;background:#423023;color:#f3d49f;padding:5px 9px;border-radius:20px;font-size:12px;margin:3px 0}.gps{background:#214332;color:#b6dfbf}.formrow{display:flex;gap:6px;flex-wrap:wrap;margin-top:8px}.formrow input,.formrow select,.login input{min-width:0;padding:10px;border:1px solid #806044;border-radius:8px;background:#fff;color:#241913;font-size:15px}.formrow input[type=text]{flex:1}.formrow input[type=number]{width:115px}.thread{background:#18110d;padding:9px;border-radius:9px;margin-top:9px;font-size:13px;line-height:1.8}.empty{text-align:center;padding:40px;color:#c9b59e}.login{max-width:380px;margin:70px auto;padding:22px}.login input{width:100%;margin:8px 0}.warning{color:#ffd09c;margin-top:8px;font-size:13px}@media(max-width:560px){.top{align-items:flex-start}.top h1{font-size:17px}.wrap{padding:9px}.grid{grid-template-columns:1fr}}
*{-webkit-text-size-adjust:100%;text-size-adjust:100%}html,body{overflow-x:hidden;max-width:100%}input,select,textarea,button{font-size:16px}
.msgrow{background:#241913;border:1px solid #d9a45c;border-radius:16px;margin:0 0 12px;padding:10px 12px}.msgrow>summary{list-style:none;cursor:pointer;display:flex;align-items:center;gap:10px}.msgrow>summary::-webkit-details-marker{display:none}.msgrow .av{width:42px;height:42px;border-radius:50%;background:#d9a45c;color:#17100d;display:grid;place-items:center;font-weight:700;flex:0 0 auto}.msgrow .mt{flex:1;min-width:0;display:flex;flex-direction:column}.msgrow .mt small{color:#bfae97;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.msgrow[open]>summary{margin-bottom:10px}.msgrow>.card{border:0;padding:0;background:transparent}
</style><style id="cashierUi">
  body{background:#0b120f!important;color:#FBF4E4}
  .card{background:#14201b!important;border:1px solid #D9B87C!important;border-radius:16px!important}
  .btn{font-size:16px!important;padding:12px 14px!important;border-radius:12px!important;font-weight:700}
  .btn.ok{background:#2e7d32!important;color:#fff!important}
  .btn.go{background:#1565c0!important;color:#fff!important}
  .btn.warn{background:#ef6c00!important;color:#fff!important}
  .btn.stop{background:#8e1b2c!important;color:#fff!important}
  .btn.gold{background:#D9B87C!important;color:#0b120f!important}
  .pill{display:inline-block;padding:4px 12px;border-radius:20px;font-weight:700;font-size:14px}
  .pill.new{background:#c62828;color:#fff} .pill.rec{background:#ef6c00;color:#fff} .pill.pre{background:#f9a825;color:#111}
  .pill.out{background:#1565c0;color:#fff} .pill.done{background:#2e7d32;color:#fff}
  .card .muted{color:#a8b5aa}
</style>
<link rel="manifest" href="manifest_cashier.webmanifest"><meta name="theme-color" content="#3b0b1d"><link rel="apple-touch-icon" href="app-192.png">
<script>if("serviceWorker" in navigator){navigator.serviceWorker.register("sw.js").catch(function(){});}</script>
</head><body>
<?php $__newN = count(array_filter($list ?? [], fn($x) => (($x['status'] ?? 'new') === 'new') && empty($x['transferred']))); ?>
<?php
  $__lf = is_file(__DIR__ . '/driver_locs.json') ? (json_decode(file_get_contents(__DIR__ . '/driver_locs.json'), true) ?: []) : [];
  $__mk = [];
  foreach (($list ?? []) as $__o) {
    $__nm = $__o['delivery']['name'] ?? 'زبون';
    $__no = substr((string)($__o['id'] ?? ''), -4);
    if (isset($__o['delivery']['lat'], $__o['delivery']['lng'])) {
      $__mk[] = ['t' => 'cust', 'lat' => (float)$__o['delivery']['lat'], 'lng' => (float)$__o['delivery']['lng'], 'txt' => '👤 ' . $__nm . ' · #' . $__no];
    }
    $__dl = $__lf[(string)($__o['id'] ?? '')] ?? null;
    if ($__dl && (time() - (int)$__dl['time']) < 900) {
      $__mk[] = ['t' => 'drv', 'lat' => (float)$__dl['lat'], 'lng' => (float)$__dl['lng'], 'txt' => '🛵 ' . ($__o['driver'] ?? 'سائق') . ' · ' . $__nm . ' #' . $__no];
    }
  }
?>
<div class="box" style="padding:0;overflow:hidden;margin:10px 0">
  <div style="padding:10px 14px;font-weight:700;color:#F3E3B5;background:#14201b">خريطة التوصيل · <span style="color:#2b7bd6">● الزبائن</span> <span style="color:#ef6c00">● السائقين</span></div>
  <div id="cashMap" style="height:300px;background:#26352e"></div>
</div>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
(function(){
  const pts = <?= json_encode($__mk, JSON_UNESCAPED_UNICODE) ?>;
  if (typeof L === 'undefined') return;
  const map = L.map('cashMap');
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {maxZoom: 19, attribution: '© OpenStreetMap'}).addTo(map);
  if (!pts.length) { map.setView([15.3694, 44.1910], 12); return; }
  const b = [];
  pts.forEach(function(p){
    const color = p.t === 'drv' ? '#ef6c00' : '#2b7bd6';
    L.circleMarker([p.lat, p.lng], {radius: 10, color: '#fff', weight: 2, fillColor: color, fillOpacity: 1}).addTo(map).bindPopup(p.txt);
    b.push([p.lat, p.lng]);
  });
  if (b.length === 1) map.setView(b[0], 15); else map.fitBounds(b, {padding: [30, 30]});
})();
</script>
<div id="newBanner" style="display:none;position:fixed;top:10px;left:10px;right:10px;z-index:999;background:linear-gradient(90deg,#c62828,#e53935);color:#fff;border-radius:16px;padding:14px 16px;box-shadow:0 10px 30px rgba(0,0,0,.5);font-size:18px;font-weight:700;cursor:pointer;animation:slideDown .4s ease">
  <span id="newBannerTxt"></span>
  <span style="float:left;opacity:.9">عرض ⬇</span>
</div>
<style>@keyframes slideDown{from{transform:translateY(-120%);opacity:0}to{transform:none;opacity:1}}
#newBanner.pulse{animation:slideDown .4s ease, glow 1.2s ease-in-out infinite alternate}@keyframes glow{from{box-shadow:0 0 0 rgba(229,57,53,0)}to{box-shadow:0 0 26px rgba(229,57,53,.9)}}</style>
<script>
(function(){
  const N = <?= (int)$__newN ?>;
  const KEY = 'cashierLastNew';
  const last = parseInt(localStorage.getItem(KEY) || '0', 10);
  const b = document.getElementById('newBanner'), t = document.getElementById('newBannerTxt');
  let ctx = null;
  function beep(){ try { ctx = ctx || new (window.AudioContext || window.webkitAudioContext)();
    [0,0.25,0.5].forEach(d=>{ const o=ctx.createOscillator(), g=ctx.createGain(); o.frequency.value=960; g.gain.value=0.3; o.connect(g); g.connect(ctx.destination); o.start(ctx.currentTime+d); o.stop(ctx.currentTime+d+0.15); });
  } catch(e){} }
  if (N > 0) {
    t.textContent = N === 1 ? '🔔 طلب جديد وصل للمحاسب' : '🔔 ' + N + ' طلبات جديدة وصلت للمحاسب';
    b.style.display = 'block'; b.classList.add('pulse');
    if (N > last) beep();
    b.addEventListener('click', function(){
      const first = document.querySelector('.msgrow, .card');
      if (first) first.scrollIntoView({behavior:'smooth', block:'start'});
      b.style.display = 'none';
    });
  }
  localStorage.setItem(KEY, String(N));
  const enable = document.getElementById('soundBtn');
  if (enable) enable.addEventListener('click', beep);
})();
</script>

<?php if (!$ok): ?><div class="login"><h2 style="color:#f4d7a6">دخول المحاسب</h2><?php if($msg):?><p><?= $e($msg) ?></p><?php endif;?><form method="post"><input type="password" name="password" placeholder="كلمة المرور" required><button class="btn" name="login" value="1">دخول</button></form></div>
<?php else: ?><div class="top"><h1>لوحة متابعة التوصيل</h1><a class="btn red" href="?logout=1">خروج</a></div><main class="wrap">
<?php if($flash):?><p class="warning"><?= $e($flash) ?></p><?php endif; ?>
<div class="stats"><div class="stat"><small>الطلبات النشطة</small><b><?= count($active) ?></b></div><div class="stat"><small>جديدة</small><b><?= $counts['new'] ?></b></div><div class="stat"><small>قيد التحضير</small><b><?= $counts['preparing'] ?></b></div><div class="stat"><small>في الطريق</small><b><?= $counts['out'] ?></b></div><div class="stat"><small>تم توصيلها</small><b><?= $counts['closed'] ?></b></div><div class="stat"><small>المتبقي بعهدة السائقين</small><b><?= number_format($totalDue) ?></b><small>ريال</small></div></div>
<div class="stats"><div class="stat"><small>إجمالي ما سجله السائقون</small><b><?= number_format($totalCollected) ?></b><small>ريال</small></div><div class="stat"><small>إجمالي ما استلمه المحاسب</small><b><?= number_format($totalReceived) ?></b><small>ريال</small></div></div>
<nav class="tabs"><a class="<?= $view==='active'?'on':'' ?>" href="?view=active">الطلبات النشطة (<?= count($active) ?>)</a><a class="<?= $view==='cash'?'on':'' ?>" href="?view=cash">عهدة تحتاج استلام (<?= count($pendingCash) ?>)</a><a class="<?= $view==='all'?'on':'' ?>" href="?view=all">كل الطلبات (<?= count($all) ?>)</a></nav>
<?php if(!$list):?><div class="empty">لا توجد طلبات في هذا القسم حالياً.</div><?php endif; ?><section class="grid">
<?php usort($list, fn($a,$b)=>((int)($b['ts']??0))<=>((int)($a['ts']??0)));
foreach($list as $o): $d=$o['delivery']??[];$hasGps=isset($d['lat'],$d['lng'])&&is_numeric($d['lat'])&&is_numeric($d['lng']);$target=$hasGps?$d['lat'].','.$d['lng']:($d['address']??'');$map='https://www.google.com/maps/search/?api=1&query='.urlencode($target);$tel=preg_replace('/[^0-9+]/','',$d['phone']??'');$collected=(int)($o['driver_collected']??0);$received=(int)($o['cashier_received']??0);$due=max(0,$collected-$received);?>
<details class="msgrow" <?= (($o['status']??'new')==='new' && empty($o['transferred'])) ? 'open' : '' ?>><summary><span class="av"><?= $e(mb_substr((string)($d['name']??'ز'),0,1)) ?></span><span class="mt"><b><?= $e($d['name']??'زبون التوصيل') ?></b><small><?= $e($o['time']??'') ?> · <?= $e(mb_strimwidth(implode('، ', array_map(fn($it)=>($it['name']??''), ($o['items']??[]))),0,42,'…')) ?></small></span><span class="pill"><?= $e($stages[$o['status']??'new']??'جديد') ?></span></summary><article class="card"><span class="pill"><?= $e($stages[$o['status']??'new']??'جديد') ?></span><h3><?= $e($d['name']??'زبون التوصيل') ?></h3><div class="muted">رقم الطلب: <?= $e($o['id']??'') ?> · <?= $e($o['time']??'') ?></div><div style="margin:8px 0">📍 <?= $e($d['address']??'') ?></div><span class="pill <?= $hasGps?'gps':'' ?>"><?= $hasGps?'✓ موقع GPS مرفق':'لا يوجد GPS' ?></span>
<div class="line"><span>الجوال</span><b dir="ltr"><?= $e($d['phone']??'') ?></b></div><?php foreach(($o['items']??[]) as $it):?><div class="line"><span><?= $e($it['name']??'') ?> × <?= (int)($it['qty']??0) ?></span><b><?= number_format((int)($it['price']??0)*(int)($it['qty']??0)) ?></b></div><?php endforeach;?>
<div class="line"><span>قيمة الطلب</span><b><?= number_format((int)($o['total']??0)) ?> ريال</b></div><div class="line"><span>رسوم التوصيل</span><b><?= number_format((int)($o['fee']??0)) ?> ريال</b></div><div class="line"><span>الإجمالي</span><b><?= number_format((int)($o['total']??0)+(int)($o['fee']??0)) ?> ريال</b></div><div class="line"><span>السائق</span><b><?= $e($o['driver']??'لم يحدد') ?></b></div>
<?php if(empty($o['transferred'])):?><form method="post" class="formrow"><input type="hidden" name="transfer_id" value="<?= $e($o['id']) ?>"><select name="driver_name" required><option value="">اختر السائق</option><?php foreach($drivers as $dv):?><option value="<?= $e($dv['name']??'') ?>" <?= ($o['driver']??'')===($dv['name']??'')?'selected':'' ?>><?= $e($dv['name']??'') ?></option><?php endforeach;?></select><input type="text" name="invoice" placeholder="رقم الفاتورة" value="<?= $e($o['invoice']??'') ?>" required><input type="number" min="0" name="fee" placeholder="رسوم التوصيل" value="<?= (int)($o['fee']??0) ?>"><button class="btn green">اعتماد وتحويل للسائق</button></form><?php else:?><span class="pill">حوّل للسائق <?= $e($o['driver']??'') ?> <?= !empty($o['driver_ack'])?'· استلم الفاتورة':'· بانتظار الاستلام' ?></span><?php endif;?>
<?php if(($o['status']??'')!=='closed'):?><div class="formrow"><?php foreach(['received'=>'استلام المحاسب','preparing'=>'بدء التحضير','out'=>'خرج للتوصيل','closed'=>'تم التوصيل'] as $s=>$label):?><a class="btn <?= $s==='closed'?'green':'' ?>" href="?act=stage&amp;s=<?= $s ?>&amp;id=<?= urlencode($o['id']) ?>" <?= $s==='closed'?'onclick="return confirm(\'تأكيد إغلاق الطلب؟\')"':'' ?>><?= $label ?></a><?php endforeach;?></div><?php endif;?>
<div class="line"><span>المبلغ الذي سجله السائق</span><b><?= number_format($collected) ?> ريال</b></div><div class="line"><span>استلمه المحاسب</span><b><?= number_format($received) ?> ريال</b></div><div class="line"><span>المتبقي على السائق</span><b style="color:<?= $due?'#ffbf86':'#a9d7a8' ?>"><?= number_format($due) ?> ريال</b></div>
<?php if($due>0):?><form method="post" class="formrow"><input type="hidden" name="cash_id" value="<?= $e($o['id']) ?>"><input type="text" inputmode="numeric" name="cash_amount" placeholder="المبلغ المستلم الآن" required><button class="btn green">تأكيد استلام المبلغ</button></form><?php endif;?>
<div class="formrow"><?php if($tel):?><a class="btn dark" href="tel:<?= $e($tel) ?>">اتصال</a><?php endif;?><a class="btn dark" href="<?= $e($map) ?>" target="_blank" rel="noopener">فتح الموقع</a></div>
<?php $thCC=array_values(array_filter($o['thread']??[], fn($m)=>!in_array(($m['ch']??'cc'),['cd','dc'],true))); $thDC=array_values(array_filter($o['thread']??[], fn($m)=>($m['ch']??'')==='dc')); ?>
<div class="thread"><b>💬 الزبون</b><?php foreach($thCC as $m):?><div><?= $e(['cashier'=>'أنت','customer'=>'الزبون','system'=>'النظام'][$m['from']??'']??'') ?>: <?= $e($m['text']??'') ?> <small><?= $e($m['time']??'') ?></small></div><?php endforeach;?><?php if(!$thCC):?><div class="muted">ما فيه رسائل</div><?php endif;?></div>
<form method="post" class="formrow"><input type="hidden" name="reply_id" value="<?= $e($o['id']) ?>"><input type="hidden" name="reply_ch" value="customer"><input type="text" name="reply_text" placeholder="رسالة للزبون" required><button class="btn" type="submit">أرسل للزبون</button></form>
<div class="thread"><b>🛵 السائق (داخلي)</b><?php foreach($thDC as $m):?><div><?= $e(['cashier'=>'أنت','driver'=>'السائق','system'=>'النظام'][$m['from']??'']??'') ?>: <?= $e($m['text']??'') ?> <small><?= $e($m['time']??'') ?></small></div><?php endforeach;?><?php if(!$thDC):?><div class="muted">ما فيه رسائل</div><?php endif;?></div>
<form method="post" class="formrow"><input type="hidden" name="reply_id" value="<?= $e($o['id']) ?>"><input type="hidden" name="reply_ch" value="driver"><input type="text" name="reply_text" placeholder="رسالة للسائق" required><button class="btn" type="submit">أرسل للسائق</button></form>
</article></details><?php endforeach;?></section></main><?php endif; ?><?php if (!empty($_SESSION['delivery_ok']) || !empty($_SESSION['driver'])): ?>
<iframe name="fcmFrame" id="fcmFrame" style="display:none"></iframe>
<form id="fcmForm" method="post" action="fcm_register.php" target="fcmFrame" style="display:none"><input type="hidden" name="token" id="fcmToken"></form>
<script>
(function(){
  function go(t){
    if(!t) return;
    if(localStorage.getItem('fcmSent')===t) return;
    document.getElementById('fcmToken').value=t;
    document.getElementById('fcmForm').submit();
    localStorage.setItem('fcmSent', t);
  }
  if(window.__fcm) go(window.__fcm);
  window.addEventListener('fcm-token', function(e){ go(e.detail); });
})();
</script>
<?php endif; ?>
</body></html>
