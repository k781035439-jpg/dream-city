<?php
/* يستقبل موقع السائق من نموذج مخفي (بدون fetch) ويحفظه لكل طلب */
session_start();
header('Content-Type: text/html; charset=utf-8');
if (empty($_SESSION['driver'])) { echo 'no'; exit; }
$id = preg_replace('/[^a-zA-Z0-9_\-]/', '', (string)($_POST['id'] ?? ''));
$lat = filter_var($_POST['lat'] ?? null, FILTER_VALIDATE_FLOAT);
$lng = filter_var($_POST['lng'] ?? null, FILTER_VALIDATE_FLOAT);
if ($id === '' || $lat === false || $lng === false || abs($lat) > 90 || abs($lng) > 180) { echo 'bad'; exit; }
$file = __DIR__ . '/driver_locs.json';
$all = is_file($file) ? (json_decode(file_get_contents($file), true) ?: []) : [];
$all[$id] = ['lat' => (float)$lat, 'lng' => (float)$lng, 'time' => time()];
file_put_contents($file, json_encode($all, JSON_UNESCAPED_UNICODE), LOCK_EX);
echo 'ok';
