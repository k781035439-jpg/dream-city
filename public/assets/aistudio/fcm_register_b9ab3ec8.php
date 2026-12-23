<?php
/* يسجّل جهاز الموظف (رقم الإشعارات) حسب دوره: محاسب أو سائق أو إدارة */
session_start();
header('Content-Type: text/html; charset=utf-8');
$token = trim((string)($_POST['token'] ?? ''));
if ($token === '' || strlen($token) > 400) { echo 'bad'; exit; }
if (!empty($_SESSION['delivery_ok'])) { $role = 'cashier'; $name = ''; }
elseif (!empty($_SESSION['driver'])) { $role = 'driver'; $name = (string)$_SESSION['driver']; }
elseif (!empty($_SESSION['ok'])) { $role = 'admin'; $name = ''; }
else { echo 'no'; exit; }
$file = __DIR__ . '/fcm_tokens.json';
$all = is_file($file) ? (json_decode(file_get_contents($file), true) ?: []) : [];
// الجهاز الواحد له دور واحد فقط
unset($all[$token]);
$all[$token] = ['role' => $role, 'name' => $name, 'time' => time()];
file_put_contents($file, json_encode($all, JSON_UNESCAPED_UNICODE), LOCK_EX);
echo 'ok';
