<?php
/* شاشة الكاشير والمطبخ (تحتاج تسجيل الدخول من صفحة الإدارة) */
date_default_timezone_set('Asia/Aden');
session_start();
if (empty($_SESSION['ok'])) {
    ?>
    <!DOCTYPE html><html lang="ar" dir="rtl"><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <body style="font-family:Tahoma;padding:40px;font-size:20px">سجّل الدخول أولاً من <a href="admin.php">صفحة الإدارة</a> ثم ارجع لهذه الصفحة.</body></html>
    <?php
    exit;
}
$file = __DIR__ . '/orders.json';
$orders = is_file($file) ? (json_decode(file_get_contents($file), true) ?: []) : [];

if (isset($_GET['act'], $_GET['id'])) {
    foreach ($orders as &$o) {
        if ($o['id'] !== $_GET['id']) continue;
        if ($_GET['act'] === 'ready')  { $o['status'] = 'ready'; }
        if ($_GET['act'] === 'new')    { $o['status'] = 'new'; }
        if ($_GET['act'] === 'closed') { $o['status'] = 'closed'; $o['closed_at'] = date('H:i'); }
    }
    unset($o);
    file_put_contents($file, json_encode($orders, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    header('Location: kitchen.php'); exit;
}
$mfile = __DIR__ . '/messages.json';
$msgs = is_file($mfile) ? (json_decode(file_get_contents($mfile), true) ?: []) : [];
if (isset($_POST['reply_id'], $_POST['reply_text'])) {
    $txt = mb_substr(trim($_POST['reply_text']), 0, 300);
    foreach ($msgs as &$m) {
        if ($m['id'] === $_POST['reply_id'] && $txt !== '') { $m['reply'] = $txt; $m['reply_time'] = date('H:i'); }
    }
    unset($m);
    file_put_contents($mfile, json_encode($msgs, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    header('Location: kitchen.php#messages'); exit;
}
if (isset($_GET['act']) && $_GET['act'] === 'clear') {
    $orders = array_values(array_filter($orders, fn($o) => $o['status'] !== 'closed'));
    file_put_contents($file, json_encode($orders, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    header('Location: kitchen.php'); exit;
}

$open = array_filter($orders, fn($o) => $o['status'] !== 'closed' && ($o['type'] ?? 'table') !== 'delivery');
$newCount = count(array_filter($orders, fn($o) => $o['status'] === 'new'));
$openTotal = array_sum(array_map(fn($o) => (int)$o['total'], $open));
$statusTxt = ['new' => 'جديد', 'ready' => 'جاهز', 'closed' => 'مدفوع'];
function waitInfo($o) {
    if (empty($o['ts'])) return ['min' => null, 'cls' => ''];
    $base = !empty($o['updated_ts']) ? $o['updated_ts'] : $o['ts'];
    $min = max(0, (int)floor((time() - $base) / 60));
    if ($o['status'] === 'ready') return ['min' => $min, 'cls' => 'ok'];
    if ($min >= 20) return ['min' => $min, 'cls' => 'late'];
    if ($min >= 10) return ['min' => $min, 'cls' => 'warn'];
    return ['min' => $min, 'cls' => 'ok'];
}
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">

<meta name="viewport" content="width=device-width, initial-scale=1">
<title>شاشة الكاشير والمطبخ - دريم سيتي</title>
<style>
  * { box-sizing: border-box; }
  body { margin: 0; font-family: "Tahoma", "Arial", sans-serif; background: #1A120D; color: #FBF5EC; font-size: 18px; }
  .top { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; padding: 14px 20px; background: #241913; border-bottom: 2px solid #E0A458; position: sticky; top: 0; z-index: 2; }
  .top h1 { margin: 0; font-size: 24px; color: #F6D9A8; }
  .stats { display: flex; gap: 10px; flex-wrap: wrap; }
  .badge { background: #3A2A1E; padding: 6px 14px; border-radius: 20px; font-weight: bold; color: #E0A458; }
  .badge.hot { background: #E0A458; color: #1A120D; }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 16px; padding: 16px; }
  .card { background: #241913; border: 1px solid #5C3A24; border-radius: 16px; padding: 16px; }
  .card.new { border: 2px solid #E0A458; box-shadow: 0 0 22px rgba(224,164,88,.3); }
  .card.ready { border: 2px solid #9DB58A; }
  .head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
  .table { font-size: 24px; font-weight: bold; color: #F6D9A8; }
  .st { font-size: 14px; padding: 3px 10px; border-radius: 12px; background: #3A2A1E; }
  .st.new { background: #E0A458; color: #1A120D; }
  .st.ready { background: #9DB58A; color: #1A120D; }
  .added { display: inline-block; background: #7A1E33; color: #FBF5EC; font-size: 13px; padding: 2px 8px; border-radius: 10px; margin-right: 6px; }
  .row { display: flex; justify-content: space-between; padding: 6px 0; border-bottom: 1px dotted #5C3A24; }
  .total { margin-top: 10px; font-size: 20px; font-weight: bold; color: #9DB58A; display: flex; justify-content: space-between; }
  .time { color: #BFAE97; font-size: 14px; margin-top: 6px; }
  .actions { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
  .btn { display: inline-block; padding: 10px 14px; border-radius: 10px; text-decoration: none; color: #1A120D; background: #E0A458; font-weight: bold; }
  .btn.g { background: #9DB58A; }
  .btn.d { background: #7A1E33; color: #FBF5EC; }
  .btn.o { background: none; color: #E0A458; border: 1px solid #E0A458; }
  .empty { padding: 30px; color: #BFAE97; }
  .clear { margin: 0 16px 16px; }
  .paid { margin-top: 24px; padding: 0 16px; }
  .paid h3 { color: #BFAE97; }
</style>
</head>
<body>
<div class="top">
  <h1>الكاشير والمطبخ</h1>
  <div class="stats"><span class="badge" id="kclock" style="direction:ltr">--:--</span>
    <span class="badge hot"><?= $newCount ?> طلب جديد</span> <button class="badge" id="soundBtn" style="cursor:pointer;border:0">🔔 الصوت</button>
    <span class="badge"><?= count($open) ?> طاولة مفتوحة</span>
    <span class="badge">إجمالي المفتوح: <?= number_format($openTotal) ?> YR</span>
  </div>
</div>

<?php if (!$open): ?>
  <p class="empty">ما فيه طلبات مفتوحة. الصفحة تتحدث كل 10 ثواني.</p>
<?php endif; ?>

<div class="grid">
<?php foreach ($open as $o): ?>
  <?php $w = waitInfo($o); $lateCls = ($w['cls'] === 'late' && $o['status'] !== 'closed') ? 'late' : ''; ?>
  <div class="card <?= htmlspecialchars($o['status']) ?> <?= $lateCls ?>">
    <div class="head">
      <span class="table">طاولة <?= htmlspecialchars($o['table']) ?></span>
      <span class="st <?= htmlspecialchars($o['status']) ?>"><?= $statusTxt[$o['status']] ?? $o['status'] ?></span>
    </div>
    <?php if (!empty($o['added'])): ?><span class="added">إضافة على الطاولة</span><?php endif; ?>
    <?php foreach ($o['items'] as $it): ?>
      <div class="row"><span><?= htmlspecialchars($it['name']) ?></span><span>× <?= (int)$it['qty'] ?> &nbsp; <?= number_format((int)$it['price'] * (int)$it['qty']) ?></span></div>
    <?php endforeach; ?>
    <div class="total"><span>المجموع</span><span><?= number_format((int)$o['total']) ?> YR</span></div>
    <?php if ($w['min'] !== null && $o['status'] !== 'closed'): ?>
      <div><span class="wait <?= $w['cls'] ?>"><?= $w['cls'] === 'late' ? '⚠️ متأخر ' : '⏱ ' ?><?= $w['min'] ?> دقيقة<?= $o['status'] === 'ready' ? ' (جاهز)' : ' انتظار' ?></span></div>
    <?php endif; ?>
    <div class="time">وقت الطلب <?= htmlspecialchars($o['time']) ?><?= !empty($o['updated']) && $o['updated'] !== $o['time'] ? ' · آخر إضافة ' . htmlspecialchars($o['updated']) : '' ?></div>
    <div class="actions">
      <?php if ($o['status'] === 'new'): ?>
        <a class="btn g" href="?act=ready&id=<?= urlencode($o['id']) ?>">جاهز للتقديم ✔</a>
      <?php else: ?>
        <a class="btn o" href="?act=new&id=<?= urlencode($o['id']) ?>">رجّعه للمطبخ</a>
      <?php endif; ?>
      <a class="btn d" href="?act=closed&id=<?= urlencode($o['id']) ?>" onclick="return confirm('تأكيد: الطاولة دفعت وتقفل الحساب؟')">دفع وإغلاق الحساب</a>
    </div>
  </div>
<?php endforeach; ?>
</div>

<div class="paid" id="messages" style="padding:0 16px">
<h3 style="color:#F6D9A8">رسائل الزبائن (<?= count(array_filter($msgs, fn($m) => $m['reply'] === '')) ?> بدون رد)</h3>
<?php if (!$msgs): ?><p style="color:#BFAE97">ما فيه رسائل.</p><?php endif; ?>
<?php foreach (array_slice($msgs, 0, 30) as $m): ?>
  <div class="card <?= $m['reply'] === '' ? 'new' : '' ?>" style="margin-bottom:12px">
    <div class="head"><span>طاولة <?= htmlspecialchars($m['table']) ?></span><span><?= htmlspecialchars($m['time']) ?></span></div>
    <div style="font-size:18px;margin-bottom:8px">💬 <?= htmlspecialchars($m['text']) ?></div>
    <?php if ($m['reply'] !== ''): ?>
      <div style="color:#9DB58A">✔ ردّيت (<?= htmlspecialchars($m['reply_time']) ?>): <?= htmlspecialchars($m['reply']) ?></div>
    <?php else: ?>
      <form method="post" style="display:flex;gap:8px">
        <input type="hidden" name="reply_id" value="<?= htmlspecialchars($m['id']) ?>">
        <input type="text" name="reply_text" placeholder="اكتب الرد" required style="flex:1;padding:10px;border-radius:8px;border:0;font-size:16px">
        <button class="btn" type="submit">رد</button>
      </form>
    <?php endif; ?>
  </div>
<?php endforeach; ?>
</div>
<?php $closed = array_filter($orders, fn($o) => $o['status'] === 'closed'); ?>
<?php if ($closed): ?>
<div class="paid">
  <h3>حسابات مغلقة (<?= count($closed) ?>)</h3>
  <a class="btn o" href="?act=clear">امسح المغلقة</a>
</div>
<?php endif; ?>
</body>
</html>
