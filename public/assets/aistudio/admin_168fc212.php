<?php
/* ===== غيّر كلمة المرور هنا قبل الاستخدام ===== */
const ADMIN_PASSWORD = 'CHANGE_ME_1234';

const CATEGORIES = ['مشروبات','سلطات','مقبلات','فتة ومخبوزات','أطباق عربية وشوربات','أرز','لحوم ودجاج ومشويات','شاورما وبروست','بحريات','فطور وفول','بيتزا وبرجر وسندوتشات','حلويات ومثلجات','كومبوهات','أخرى'];

session_start();
$dataFile = __DIR__ . '/menu_data.json';
$imgDir = __DIR__ . '/images';
$msg = '';
$msgErr = false;

if (isset($_POST['login'])) {
    if (hash_equals(ADMIN_PASSWORD, $_POST['password'] ?? '')) {
        $_SESSION['ok'] = true;
    } else {
        $msg = 'كلمة المرور غلط'; $msgErr = true;
    }
}
if (isset($_GET['logout'])) {
    session_destroy();
    header('Location: admin.php');
    exit;
}

$loggedIn = !empty($_SESSION['ok']);

// رفع صورة وحفظها، ترجع المسار أو null
function saveImage($file, $imgDir) {
    if (!$file || ($file['error'] ?? 1) !== UPLOAD_ERR_OK) return null;
    $ext = strtolower(pathinfo($file['name'], PATHINFO_EXTENSION));
    if (!in_array($ext, ['jpg','jpeg','png','webp','gif'])) return null;
    if (!is_dir($imgDir)) mkdir($imgDir, 0777, true);
    $name = uniqid('img_') . '.' . $ext;
    if (move_uploaded_file($file['tmp_name'], $imgDir . '/' . $name)) {
        return 'images/' . $name;
    }
    return null;
}

if ($loggedIn && isset($_POST['save'])) {
    $names = $_POST['name'] ?? [];
    $prices = $_POST['price'] ?? [];
    $cats = $_POST['cat'] ?? [];
    $oldImgs = $_POST['oldimg'] ?? [];
    $delete = $_POST['delete'] ?? [];
    $delImg = $_POST['delimg'] ?? [];
    $newFiles = $_FILES['img'] ?? null;

    $new = [];
    foreach ($names as $i => $name) {
        if (in_array((string)$i, $delete, true)) continue;
        $name = trim($name);
        if ($name === '') continue;
        $price = (int)preg_replace('/[^0-9]/', '', $prices[$i] ?? '0');
        $img = $oldImgs[$i] ?? '';
        if (in_array((string)$i, $delImg, true)) $img = '';
        if ($newFiles && isset($newFiles['name'][$i])) {
            $f = ['name' => $newFiles['name'][$i], 'tmp_name' => $newFiles['tmp_name'][$i], 'error' => $newFiles['error'][$i]];
            $saved = saveImage($f, $imgDir);
            if ($saved) $img = $saved;
        }
        $row = ['name' => $name, 'price' => $price, 'cat' => $cats[$i] ?? 'أخرى'];
        $d = trim($_POST['desc'][$i] ?? ''); if ($d !== '') $row['desc'] = $d;
        $tg = array_values(array_filter(array_map('trim', explode(',', $_POST['tags'][$i] ?? ''))));
        if ($tg) $row['tags'] = $tg;
        if ($img !== '') $row['img'] = $img;
        $new[] = $row;
    }

    if (!empty($_POST['new_name'])) {
        $row = ['name' => trim($_POST['new_name']),
                'price' => (int)preg_replace('/[^0-9]/', '', $_POST['new_price'] ?? '0'),
                'cat' => $_POST['new_cat'] ?? 'أخرى'];
        $nd = trim($_POST['new_desc'] ?? ''); if ($nd !== '') $row['desc'] = $nd;
        $nt = array_values(array_filter(array_map('trim', explode(',', $_POST['new_tags'] ?? ''))));
        if ($nt) $row['tags'] = $nt;
        if (!empty($_FILES['new_img']['name'])) {
            $saved = saveImage($_FILES['new_img'], $imgDir);
            if ($saved) $row['img'] = $saved;
        }
        $new[] = $row;
    }

    $ok = file_put_contents($dataFile, json_encode($new, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT), LOCK_EX);
    if ($ok === false) {
        $msg = 'فشل الحفظ: تأكد إن ملف menu_data.json مو مفتوح في المفكرة، وإن المجلد يسمح بالكتابة';
        $msgErr = true;
    } else {
        header('Location: admin.php?saved=1');
        exit;
    }
}
if (isset($_GET['saved'])) $msg = 'تم الحفظ ✔';

$items = $loggedIn ? (json_decode(file_get_contents($dataFile), true) ?: []) : [];
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>إدارة المنيو - دريم سيتي</title>
<style>
  * { box-sizing: border-box; }
  body { margin: 0; font-family: "Tahoma", "Arial", sans-serif; background: #F6FAF1; color: #1F3D17; }
  .wrap { max-width: 900px; margin: 0 auto; padding: 16px; }
  h1 { color: #3E7B27; margin: 8px 0 14px; font-size: 22px; }
  .card { background: #fff; border: 2px solid #3E7B27; border-radius: 14px; padding: 16px; }
  .msg { background: #EEF6E6; color: #1F4A17; border-radius: 8px; padding: 10px; margin-bottom: 12px; font-weight: bold; }
  .err { background: #FDE7E7; color: #9B1C1C; }
  input[type=text], input[type=password], input[type=number], select { padding: 8px; border: 1px solid #CFE3BE; border-radius: 8px; font-size: 14px; }
  .btn { background: #3E7B27; color: #fff; border: 0; border-radius: 8px; padding: 10px 18px; font-size: 15px; cursor: pointer; text-decoration: none; display: inline-block; }
  .btn.dark { background: #1F4A17; }
  .btn.gray { background: #7A8B74; }
  table { width: 100%; border-collapse: collapse; }
  td { padding: 6px 4px; border-bottom: 1px solid #E5EFDA; vertical-align: middle; }
  td.name input { width: 100%; }
  td.price input { width: 100px; direction: ltr; text-align: right; }
  td.cat select { max-width: 160px; }
  td.img { width: 150px; font-size: 12px; }
  td.img img { width: 48px; height: 48px; object-fit: cover; border-radius: 8px; display: block; margin-bottom: 4px; }
  td.del { text-align: center; width: 60px; font-size: 13px; }
  .add { margin-top: 14px; padding-top: 12px; border-top: 2px dashed #3E7B27; display: flex; gap: 8px; flex-wrap: wrap; align-items: center; }
  .add input[name=new_name] { flex: 1 1 220px; }
  .add input[name=new_price] { width: 110px; direction: ltr; }
  .top { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; }
  .login { max-width: 360px; margin: 60px auto; }
  .login input { width: 100%; margin-bottom: 10px; }
  .login .btn { width: 100%; }
  .count { color: #6B7F63; font-size: 13px; }
</style>
</head>
<body>
<div class="wrap">

<?php if (!$loggedIn): ?>
  <div class="card login">
    <h1>إدارة المنيو</h1>
    <?php if ($msg): ?><div class="msg err"><?= htmlspecialchars($msg) ?></div><?php endif; ?>
    <form method="post">
      <input type="password" name="password" placeholder="كلمة المرور" required>
      <button class="btn" name="login" value="1">دخول</button>
    </form>
  </div>

<?php else: ?>
  <div class="top">
    <h1>إدارة المنيو</h1>
    <div>
      <a class="btn dark" href="index.php" target="_blank">فتح المنيو</a>
      <a class="btn dark" href="kitchen.php" target="_blank">شاشة المطبخ</a>
      <a class="btn dark" href="settings.php">⚙️ الإعدادات والسائقين</a>
      <a class="btn dark" href="reports.php" target="_blank">📊 تقرير اليوم</a>
      <a class="btn gray" href="?logout=1">خروج</a>
    </div>
  </div>

  <?php if ($msg): ?><div class="msg <?= $msgErr ? 'err' : '' ?>"><?= htmlspecialchars($msg) ?></div><?php endif; ?>

  <div class="card">
    <p class="count">عدد الوجبات: <?= count($items) ?></p>
    <form method="post" enctype="multipart/form-data">
      <table>
        <?php foreach ($items as $i => $it): ?>
        <tr>
          <td class="name"><input type="text" name="name[<?= $i ?>]" value="<?= htmlspecialchars($it['name'], ENT_QUOTES, 'UTF-8') ?>"></td>
          <td class="price"><input type="number" name="price[<?= $i ?>]" value="<?= (int)$it['price'] ?>"></td>
          <td class="cat">
            <select name="cat[<?= $i ?>]">
              <?php foreach (CATEGORIES as $c): ?>
                <option value="<?= htmlspecialchars($c, ENT_QUOTES, 'UTF-8') ?>" <?= (($it['cat'] ?? '') === $c) ? 'selected' : '' ?>><?= htmlspecialchars($c, ENT_QUOTES, 'UTF-8') ?></option>
              <?php endforeach; ?>
            </select>
          </td>
          <td><input type="text" name="desc[<?= $i ?>]" value="<?= htmlspecialchars($it['desc'] ?? '', ENT_QUOTES, 'UTF-8') ?>" placeholder="وصف قصير" style="width:160px"></td>
          <td><input type="text" name="tags[<?= $i ?>]" value="<?= htmlspecialchars(implode(',', $it['tags'] ?? []), ENT_QUOTES, 'UTF-8') ?>" placeholder="حار,عائلة,مميز" style="width:130px"></td>
          <td class="img">
            <?php if (!empty($it['img'])): ?>
              <img src="<?= htmlspecialchars($it['img'], ENT_QUOTES, 'UTF-8') ?>" alt="">
              <label><input type="checkbox" name="delimg[]" value="<?= $i ?>"> حذف الصورة</label><br>
            <?php endif; ?>
            <input type="hidden" name="oldimg[<?= $i ?>]" value="<?= htmlspecialchars($it['img'] ?? '', ENT_QUOTES, 'UTF-8') ?>">
            <input type="file" name="img[<?= $i ?>]" accept="image/*">
          </td>
          <td class="del"><label><input type="checkbox" name="delete[]" value="<?= $i ?>"> حذف</label></td>
        </tr>
        <?php endforeach; ?>
      </table>

      <div class="add">
        <input type="text" name="new_name" placeholder="اسم وجبة جديدة">
        <input type="number" name="new_price" placeholder="السعر">
        <select name="new_cat">
          <?php foreach (CATEGORIES as $c): ?><option><?= htmlspecialchars($c, ENT_QUOTES, 'UTF-8') ?></option><?php endforeach; ?>
        </select>
        <input type="text" name="new_desc" placeholder="وصف قصير" style="width:180px">
        <input type="text" name="new_tags" placeholder="حار,عائلة,مميز" style="width:150px">
        <input type="file" name="new_img" accept="image/*">
      </div>

      <p style="margin-top:14px"><button class="btn" name="save" value="1">حفظ التغييرات</button></p>
    </form>
  </div>
<?php endif; ?>

</div>
</body>
</html>
