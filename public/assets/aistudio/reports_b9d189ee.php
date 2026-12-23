<?php
/* تقرير اليوم: عدد الطلبات والمبيعات (للمدير، يحتاج تسجيل الدخول من الإدارة) */
date_default_timezone_set('Asia/Aden');
session_start();
if (empty($_SESSION['ok'])) { echo '<!DOCTYPE html><html lang="ar" dir="rtl"><meta charset="UTF-8"><body style="font-family:Tahoma;padding:40px">سجّل الدخول أولاً من <a href="admin.php">صفحة الإدارة</a>.</body></html>'; exit; }
$orders = is_file(__DIR__ . '/orders.json') ? (json_decode(file_get_contents(__DIR__ . '/orders.json'), true) ?: []) : [];
$today = date('Y-m-d');
$day = array_values(array_filter($orders, fn($o) => !empty($o['ts']) && date('Y-m-d', $o['ts']) === $today));
$sum = fn($arr) => array_sum(array_map(fn($o) => (int)$o['total'], $arr));
$tbl = array_filter($day, fn($o) => ($o['type'] ?? 'table') === 'table');
$dlv = array_filter($day, fn($o) => ($o['type'] ?? '') === 'delivery');
$stLbl = ['new'=>'جديد','received'=>'وصل للمحاسب','preparing'=>'يتجهز','out'=>'في الطريق','ready'=>'جاهز','closed'=>'مدفوع/مغلق'];
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>تقرير اليوم</title>
<style>body{font-family:Tahoma,Arial;background:#FBF5EC;color:#2B1D12;margin:0;padding:16px}h1{color:#C2671C}.cards{display:grid;grid-template-columns:repeat(auto-fill,minmax(180px,1fr));gap:12px}.c{background:#fff;border:1px solid #E0C9A8;border-radius:12px;padding:14px}.c b{display:block;font-size:24px;color:#8A4512}table{width:100%;border-collapse:collapse;margin-top:14px;background:#fff}td,th{border-bottom:1px solid #eee;padding:8px;text-align:right}</style></head>
<body>
<h1>تقرير اليوم (<?= htmlspecialchars($today) ?>)</h1>
<div class="cards">
  <div class="c">إجمالي الطلبات<b><?= count($day) ?></b></div>
  <div class="c">مبيعات اليوم<b><?= number_format($sum($day)) ?> YR</b></div>
  <div class="c">طلبات الطاولات<b><?= count($tbl) ?> · <?= number_format($sum($tbl)) ?> YR</b></div>
  <div class="c">طلبات التوصيل<b><?= count($dlv) ?> · <?= number_format($sum($dlv)) ?> YR</b></div>
</div>
<table><tr><th>الوقت</th><th>النوع</th><th>الطلب</th><th>المجموع</th><th>الحالة</th></tr>
<?php foreach (array_reverse($day) as $o): ?>
<tr><td><?= htmlspecialchars($o['time']) ?></td><td><?= ($o['type'] ?? '') === 'delivery' ? 'توصيل' : 'طاولة ' . htmlspecialchars($o['table']) ?></td>
<td><?php foreach ($o['items'] as $it) echo htmlspecialchars($it['name']) . ' × ' . (int)$it['qty'] . '<br>'; ?></td>
<td><?= number_format((int)$o['total']) ?></td><td><?= htmlspecialchars($stLbl[$o['status']] ?? $o['status']) ?></td></tr>
<?php endforeach; ?>
</table>
</body></html>
