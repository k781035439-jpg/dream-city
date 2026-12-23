<?php
/* لوحة السائق: الطلبات المسندة وتسجيل المبالغ المحصلة */
date_default_timezone_set('Asia/Aden');
session_start();
$cfg = is_file(__DIR__.'/settings.json') ? (json_decode(file_get_contents(__DIR__.'/settings.json'),true) ?: []) : [];
$drivers = $cfg['drivers'] ?? []; $file=__DIR__.'/orders.json'; $msg='';
$e=fn($v)=>htmlspecialchars((string)$v,ENT_QUOTES,'UTF-8');
function driver_load($f){return is_file($f)?(json_decode(file_get_contents($f),true)?:[]):[];}
function driver_save($f,$a){return file_put_contents($f,json_encode($a,JSON_UNESCAPED_UNICODE|JSON_PRETTY_PRINT),LOCK_EX)!==false;}
if(isset($_POST['login'])){$found=false;foreach($drivers as $dv){if(($dv['name']??'')===($_POST['name']??'')&&hash_equals((string)($dv['pin']??''),(string)($_POST['pin']??''))){session_regenerate_id(true);$_SESSION['driver']=$dv['name'];$found=true;break;}}if(!$found)$msg='الاسم أو الرقم السري غير صحيح';}
if(isset($_GET['logout'])){unset($_SESSION['driver']);header('Location: driver.php');exit;}
$me=$_SESSION['driver']??'';$orders=$me!==''?driver_load($file):[];
if($me!==''&&isset($_GET['act'],$_GET['id'])){$changed=false;foreach($orders as &$o){if(($o['id']??'')!==$_GET['id']||($o['driver']??'')!==$me||empty($o['transferred']))continue;$o['thread']=$o['thread']??[];if($_GET['act']==='ack'){$o['driver_ack']=true;$o['thread'][]=['from'=>'system','text'=>'استلم السائق '.$me.' الفاتورة','time'=>date('H:i'),'ch'=>'cd'];$changed=true;}if($_GET['act']==='out'){$o['status']='out';$o['thread'][]=['from'=>'system','text'=>'السائق خرج بالطلب إليك','time'=>date('H:i'),'ch'=>'cd'];$changed=true;}}unset($o);if($changed)driver_save($file,$orders);header('Location: driver.php');exit;}
if($me!==''&&isset($_POST['deliver_id'])){$amount=max(0,(int)preg_replace('/[^0-9]/','',(string)($_POST['collected']??'0')));$found=false;foreach($orders as &$o){if(($o['id']??'')!==$_POST['deliver_id']||($o['driver']??'')!==$me||empty($o['transferred']))continue;$o['status']='closed';$o['closed_at']=date('H:i');$o['driver_collected']=$amount;$o['driver_collected_at']=date('Y-m-d H:i:s');$o['cashier_received']=(int)($o['cashier_received']??0);$o['thread']=$o['thread']??[];$o['thread'][]=['from'=>'system','text'=>'تم تسجيل التسليم، والمبلغ المحصل من الزبون '.$amount.' ريال','time'=>date('H:i'),'ch'=>'cd'];$found=true;break;}unset($o);if($found)driver_save($file,$orders);header('Location: driver.php');exit;}
if($me!==''&&isset($_POST['reply_id'],$_POST['reply_text'])){$txt=mb_substr(trim((string)$_POST['reply_text']),0,300);foreach($orders as &$o){if(($o['id']??'')===$_POST['reply_id']&&($o['driver']??'')===$me&&$txt!==''){$o['thread']=$o['thread']??[];$o['thread'][]=['from'=>'driver','text'=>$txt,'time'=>date('H:i'),'ch'=>((($_POST['reply_ch']??'')==='customer')?'cd':'dc')];}}unset($o);driver_save($file,$orders);header('Location: driver.php');exit;}
$mine=$me!==''?array_values(array_filter($orders,fn($o)=>($o['type']??'')==='delivery'&&($o['driver']??'')===$me&&!empty($o['transferred']))):[];
$active=array_values(array_filter($mine,fn($o)=>($o['status']??'')!=='closed'));
$collected=array_sum(array_map(fn($o)=>(int)($o['driver_collected']??0),$mine));$handed=array_sum(array_map(fn($o)=>(int)($o['cashier_received']??0),$mine));$due=max(0,$collected-$handed);
?>
<!DOCTYPE html><html lang="ar" dir="rtl"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>السائق - دريم سيتي</title><style>
*{box-sizing:border-box}body{margin:0;background:#17100d;color:#f8f1e8;font-family:Tahoma,Arial,sans-serif}.top{background:#241913;border-bottom:2px solid #d9a45c;padding:14px 17px;display:flex;justify-content:space-between;align-items:center;gap:8px}.top h1{margin:0;color:#f4d7a6;font-size:20px}.wrap{max-width:1100px;margin:auto;padding:13px}.login{max-width:390px;margin:65px auto;background:#251a14;border:1px solid #d9a45c;border-radius:14px;padding:22px}.login input{display:block;width:100%;padding:12px;margin:9px 0;border:0;border-radius:8px;font-size:17px}.btn{display:inline-block;padding:11px 14px;border:0;border-radius:9px;background:#d9a45c;color:#21150f;font-weight:bold;text-decoration:none;font-size:15px;cursor:pointer;margin:3px}.btn.green{background:#9bb68c}.btn.red{background:#7a1e33;color:#fff}.btn.dark{background:#443126;color:#f4d7a6}.stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(140px,1fr));gap:9px;margin-bottom:13px}.stat,.card{background:#251a14;border:1px solid #65452d;border-radius:13px;padding:13px}.stat small{color:#c9b59e}.stat b{display:block;color:#f4d7a6;font-size:23px;margin-top:5px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(300px,1fr));gap:12px}.card{border-top:3px solid #d9a45c}.card h3{color:#f4d7a6;margin:4px 0;font-size:21px}.line{display:flex;justify-content:space-between;gap:8px;padding:7px 0;border-bottom:1px dotted #5b3c29}.muted{font-size:13px;color:#c3b09a}.pill{display:inline-block;padding:5px 9px;border-radius:20px;background:#423023;color:#f3d49f;font-size:12px}.gps{background:#214332;color:#b6dfbf}.actions{display:flex;gap:6px;flex-wrap:wrap;margin-top:10px}.empty{text-align:center;padding:35px;color:#c9b59e}.thread{background:#18110d;border-radius:9px;padding:9px;margin-top:9px;font-size:13px;line-height:1.8}.cashform{display:flex;gap:6px;flex-wrap:wrap;margin-top:10px}.cashform input{flex:1;min-width:110px;padding:11px;border:1px solid #806044;border-radius:8px;font-size:16px}@media(max-width:560px){.grid{grid-template-columns:1fr}.top h1{font-size:17px}}
</style><style id="driverUi">
  body{background:#0b120f!important;color:#FBF4E4;font-size:17px}
  .card,.box{background:#14201b!important;border:1px solid #D9B87C!important;border-radius:16px!important}
  .btn{font-size:17px!important;padding:14px!important;border-radius:14px!important;font-weight:700;width:100%;margin-top:8px}
  .btn.go{background:#1565c0!important;color:#fff!important}
  .btn.ok{background:#2e7d32!important;color:#fff!important}
  .btn.warn{background:#ef6c00!important;color:#fff!important}
  .btn.gold{background:#D9B87C!important;color:#0b120f!important}
</style>
<link rel="manifest" href="manifest_driver.webmanifest"><meta name="theme-color" content="#3b0b1d"><link rel="apple-touch-icon" href="app-192.png">
<script>if("serviceWorker" in navigator){navigator.serviceWorker.register("sw.js").catch(function(){});}</script>
</head><body>
<?php if($me===''):?><div class="login"><h2 style="color:#f4d7a6">دخول السائق</h2><?php if($msg):?><p style="color:#ffb38f"><?= $e($msg) ?></p><?php endif;?><?php if(!$drivers):?><p>لا يوجد سائقون مضافون. أضف السائق من إعدادات النظام.</p><?php endif;?><form method="post"><input name="name" placeholder="اسم السائق" required><input type="password" name="pin" placeholder="الرقم السري" required><button class="btn" name="login" value="1">دخول</button></form></div>
<?php else:?><header class="top"><h1>لوحة السائق: <?= $e($me) ?></h1><a class="btn red" href="?logout=1">خروج</a></header><main class="wrap"><div class="stats"><div class="stat"><small>الطلبات النشطة</small><b><?= count($active) ?></b></div><div class="stat"><small>طلبات تم توصيلها</small><b><?= count($mine)-count($active) ?></b></div><div class="stat"><small>إجمالي النقد المحصل</small><b><?= number_format($collected) ?></b><small>ريال</small></div><div class="stat"><small>سلّمه للمحاسب</small><b><?= number_format($handed) ?></b><small>ريال</small></div><div class="stat"><small>المتبقي في عهدتك</small><b><?= number_format($due) ?></b><small>ريال</small></div></div>
<?php if(!$mine):?><div class="empty">لا توجد طلبات محولة لك حتى الآن.</div><?php endif;?><section class="grid"><?php foreach($mine as $o):$d=$o['delivery']??[];$gps=isset($d['lat'],$d['lng'])&&is_numeric($d['lat'])&&is_numeric($d['lng']);$dest=$gps?$d['lat'].','.$d['lng']:($d['address']??'');$map='https://www.google.com/maps/dir/?api=1&destination='.urlencode($dest).'&travelmode=driving';$tel=preg_replace('/[^0-9+]/','',$d['phone']??'');$closed=($o['status']??'')==='closed';$got=(int)($o['driver_collected']??0);$given=(int)($o['cashier_received']??0);?>
<article class="card"><span class="pill"><?= $closed?'تم التوصيل':'طلب نشط' ?></span><h3><?= $e($d['name']??'') ?></h3><div class="muted">طلب رقم <?= $e($o['id']??'') ?> · <?= $e($o['time']??'') ?></div><p>📍 <?= $e($d['address']??'') ?></p><span class="pill <?= $gps?'gps':'' ?>"><?= $gps?'✓ موقع GPS محدد':'استخدم العنوان المكتوب' ?></span><div class="line"><span>رقم الجوال</span><b dir="ltr"><?= $e($d['phone']??'') ?></b></div><?php foreach(($o['items']??[]) as $it):?><div class="line"><span><?= $e($it['name']??'') ?> × <?= (int)($it['qty']??0) ?></span><b><?= number_format((int)($it['price']??0)*(int)($it['qty']??0)) ?></b></div><?php endforeach;?><div class="line"><span>قيمة الطلب مع التوصيل</span><b><?= number_format((int)($o['total']??0)+(int)($o['fee']??0)) ?> ريال</b></div><div class="line"><span>رقم الفاتورة</span><b><?= $e($o['invoice']??'-') ?></b></div>
<div class="actions"><a class="btn" href="<?= $e($map) ?>" target="_blank" rel="noopener">افتح الاتجاهات</a><button type="button" class="btn green gpsShare" data-order="<?= $e($o['id']) ?>">📍 مشاركة موقعي للزبون</button><?php if($tel):?><a class="btn green" href="tel:<?= $e($tel) ?>">اتصال بالزبون</a><?php endif;?><?php if(!$closed&&!empty($o['driver_ack'])):?><span class="pill gps">استلمت الفاتورة</span><?php elseif(!$closed):?><a class="btn dark" href="?act=ack&amp;id=<?= urlencode($o['id']) ?>">تأكيد استلام الفاتورة</a><?php endif;?><?php if(!$closed&&($o['status']??'')!=='out'):?><a class="btn dark" href="?act=out&amp;id=<?= urlencode($o['id']) ?>">خرجت للتوصيل</a><?php endif;?></div>
<?php if(!$closed):?><form method="post" class="cashform" onsubmit="return confirm('تأكيد تسليم الطلب؟ تأكد من إدخال المبلغ الذي استلمته من الزبون.');"><input type="hidden" name="deliver_id" value="<?= $e($o['id']) ?>"><input type="number" name="collected" min="0" placeholder="النقد المستلم من الزبون (ريال)" required><button class="btn green">تم التوصيل وتسجيل المبلغ</button></form><?php else:?><div class="line"><span>سجلت أنك استلمت</span><b><?= number_format($got) ?> ريال</b></div><div class="line"><span>استلمه المحاسب</span><b><?= number_format($given) ?> ريال</b></div><div class="line"><span>المتبقي</span><b><?= number_format(max(0,$got-$given)) ?> ريال</b></div><?php endif;?>
<?php $thCD=array_values(array_filter($o['thread']??[], fn($m)=>($m['ch']??'')==='cd')); $thDC2=array_values(array_filter($o['thread']??[], fn($m)=>($m['ch']??'')==='dc')); ?>
<div class="thread"><b>💬 الزبون</b><?php foreach($thCD as $m):?><div><?= $e(['driver'=>'أنت','customer'=>'الزبون','system'=>'النظام'][$m['from']??'']??'') ?>: <?= $e($m['text']??'') ?></div><?php endforeach;?><?php if(!$thCD):?><div class="muted">ما فيه رسائل</div><?php endif;?></div>
<form method="post" class="formrow"><input type="hidden" name="reply_id" value="<?= $e($o['id']) ?>"><input type="hidden" name="reply_ch" value="customer"><input type="text" name="reply_text" placeholder="رسالة للزبون" required><button class="btn" type="submit">أرسل للزبون</button></form>
<div class="thread"><b>🧾 المحاسب (داخلي)</b><?php foreach($thDC2 as $m):?><div><?= $e(['driver'=>'أنت','cashier'=>'المحاسب','system'=>'النظام'][$m['from']??'']??'') ?>: <?= $e($m['text']??'') ?></div><?php endforeach;?><?php if(!$thDC2):?><div class="muted">ما فيه رسائل</div><?php endif;?></div>
<form method="post" class="formrow"><input type="hidden" name="reply_id" value="<?= $e($o['id']) ?>"><input type="hidden" name="reply_ch" value="cashier"><input type="text" name="reply_text" placeholder="رسالة للمحاسب" required><button class="btn" type="submit">أرسل للمحاسب</button></form></article><?php endforeach;?></section></main><?php endif;?>
<script>
(function(){
 document.querySelectorAll('.gpsShare').forEach(function(btn){
  let watchId=null, sending=false;
  const original='📍 مشاركة موقعي للزبون';
  function stopSharing(){
   if(watchId!==null){navigator.geolocation.clearWatch(watchId);watchId=null;}
   btn.dataset.sharing='0';btn.disabled=false;btn.textContent=original;
  }
  btn.addEventListener('click',function(){
   if(watchId!==null){stopSharing();return;}
   if(!window.isSecureContext){alert('مشاركة الموقع تحتاج فتح الموقع عبر HTTPS.');return;}
   if(!navigator.geolocation){alert('المتصفح لا يدعم تحديد الموقع.');return;}
   btn.disabled=true;btn.textContent='جارٍ طلب إذن الموقع…';
   watchId=navigator.geolocation.watchPosition(async function(pos){
    if(sending)return;
    sending=true;btn.dataset.sharing='1';btn.disabled=false;btn.textContent='📍 مشاركة الموقع مفعّلة · إيقاف';
    try{
           await new Promise(function(res){ const f=document.getElementById('locPostForm'); document.getElementById('locFrame').onload=function(){res();}; document.getElementById('locPostId').value=btn.dataset.order; document.getElementById('locPostLat').value=pos.coords.latitude; document.getElementById('locPostLng').value=pos.coords.longitude; f.submit(); setTimeout(res,4000); });
      btn.textContent='📍 مشاركة الموقع مفعّلة · إيقاف';
    }catch(e){btn.textContent='فشل الاتصال · تحقق من الإنترنت';}
    finally{sending=false;}
   },function(err){
    stopSharing();
    const messages={1:'يجب السماح للمتصفح بالوصول إلى الموقع.',2:'تعذر تحديد الموقع. تحقق من GPS والإنترنت.',3:'انتهت مهلة تحديد الموقع. حاول مرة أخرى.'};
    alert(messages[err.code]||'تعذر الوصول للموقع.');
   },{enableHighAccuracy:true,maximumAge:3000,timeout:20000});
  });
 });
})();
</script>
<iframe name="locFrame" id="locFrame" style="display:none"></iframe>
<form id="locPostForm" method="post" action="loc_post.php" target="locFrame" style="display:none"><input type="hidden" name="id" id="locPostId"><input type="hidden" name="lat" id="locPostLat"><input type="hidden" name="lng" id="locPostLng"></form>
<?php if (!empty($_SESSION['delivery_ok']) || !empty($_SESSION['driver'])): ?>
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
