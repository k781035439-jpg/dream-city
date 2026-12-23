<?php
/* الواجهة الرئيسية لتطبيق الموظفين: المحاسب، السائق، الإدارة */
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<title>دريم سيتي - الموظفين</title>
<link rel="manifest" href="manifest_staff.webmanifest">
<meta name="theme-color" content="#0E3B2E">
<link rel="apple-touch-icon" href="app-192.png">
<style>
  *{box-sizing:border-box}
  body{margin:0;min-height:100vh;font-family:Tahoma,Arial,sans-serif;background:linear-gradient(180deg,#06150F,#0C2219);color:#FBF4E4;display:flex;flex-direction:column}
  .top{text-align:center;padding:28px 16px 10px}
  .top img{width:110px;height:110px;border-radius:50%;border:2px solid #C9A45C;box-shadow:0 0 30px rgba(201,164,92,.35)}
  .top h1{margin:12px 0 4px;font-size:22px;color:#F3E3B5}
  .top p{margin:0;color:#A8B5AA;font-size:14px}
  .grid{display:grid;gap:14px;padding:18px 16px;max-width:520px;width:100%;margin:0 auto}
  .tile{display:flex;align-items:center;gap:14px;text-decoration:none;color:#FBF4E4;background:rgba(251,244,228,.04);border:1px solid #C9A45C;border-radius:18px;padding:18px 16px;box-shadow:0 10px 24px rgba(0,0,0,.35);transition:transform .15s}
  .tile:active{transform:scale(.98)}
  .ic{width:58px;height:58px;border-radius:16px;display:grid;place-items:center;font-size:30px;flex:0 0 auto}
  .cash .ic{background:#1565c0}.drv .ic{background:#ef6c00}.adm .ic{background:#2e7d32}
  .tile b{display:block;font-size:19px;color:#F3E3B5}
  .tile small{color:#A8B5AA;font-size:13px}
  .foot{margin-top:auto;text-align:center;padding:16px;color:#7f8f84;font-size:12px}
</style>
</head>
<body>
  <div class="top">
    <img src="logo.png" alt="دريم سيتي">
    <h1>تطبيق الموظفين</h1>
    <p>اختر شاشتك وادخل بكلمتك الخاصة</p>
  </div>
  <div class="grid">
    <a class="tile cash" href="delivery.php"><div class="ic">🧾</div><div><b>المحاسب</b><small>الطلبات الجديدة، الفواتير، التحويل للسائق، النقد</small></div></a>
    <a class="tile drv" href="driver.php"><div class="ic">🛵</div><div><b>السائق</b><small>طلباتك، الخريطة، مشاركة موقعك، التسليم</small></div></a>
    <a class="tile adm" href="admin.php"><div class="ic">⚙️</div><div><b>الإدارة</b><small>المنيو والأسعار والإعدادات والسائقين</small></div></a>
  </div>
  <div class="foot">مطاعم دريم سيتي · للموظفين فقط</div>
<script>if("serviceWorker" in navigator){navigator.serviceWorker.register("sw.js").catch(function(){});}</script>
</body>
</html>
