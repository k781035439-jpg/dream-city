<?php
$items = json_decode(file_get_contents(__DIR__ . '/menu_data.json'), true) ?: [];
$defaults = [
  'restaurant_name' => 'مطاعم دريم سيتي', 'tagline' => 'مذاق ما ينتسي',
  'show_clock' => true, 'show_offers' => true, 'show_time_offers' => true, 'show_features' => true,
  'show_ticker' => true, 'show_featured' => true, 'show_search' => true, 'show_bubble' => true,
  'show_fab' => true, 'show_cart' => true, 'default_theme' => 'auto', 'whatsapp' => '', 'show_delivery' => true, 'delivery_only' => true,
  'features' => [['title' => 'طعم أصيل', 'text' => 'وصفات تحضر بعناية يومياً'], ['title' => 'طلب من طاولتك', 'text' => 'اختر وأرسل الطلب بدون انتظار'], ['title' => 'أجواء مريحة', 'text' => 'مكان يناسب العائلة والأصدقاء']],
  'offers' => [['title' => 'للعائلات', 'text' => 'وجبات مشكلة تكفي 4 أشخاص']],
  'time_offers' => [['from' => 6, 'to' => 11, 'title' => 'فطور الصباح', 'text' => 'فول وبيض وعصير طازج'], ['from' => 16, 'to' => 19, 'title' => 'عصرية', 'text' => 'قهوة مع حلى اليوم'], ['from' => 19, 'to' => 24, 'title' => 'سهرة', 'text' => 'مشاوي وكنافة بعد العشا']],
];
$cfgFile = __DIR__ . '/settings.json';
$S = array_merge($defaults, is_file($cfgFile) ? (json_decode(file_get_contents($cfgFile), true) ?: []) : []);
$S['show_bubble'] = false; // الكاتب الإلكتروني ملغي
$S['tagline'] = ''; // إخفاء الجملة تحت الشعار
$order = ['مشروبات','سلطات','مقبلات','فتة ومخبوزات','أطباق عربية وشوربات','أرز','لحوم ودجاج ومشويات','شاورما وبروست','بحريات','فطور وفول','بيتزا وبرجر وسندوتشات','حلويات ومثلجات','كومبوهات','أخرى'];
$h = (int)date('G');
$activeTime = array_values(array_filter($S['time_offers'], fn($o) => $h >= $o['from'] && $h < $o['to']));
$groups = [];
foreach ($items as $it) { $c = $it['cat'] ?? 'أخرى'; $groups[$c][] = $it; }
$cats = [];
foreach ($order as $c) if (!empty($groups[$c])) $cats[] = ['name' => $c, 'items' => $groups[$c]];
foreach ($groups as $c => $list) if (!in_array($c, $order)) $cats[] = ['name' => $c, 'items' => $list];
$e = fn($s) => htmlspecialchars((string)$s, ENT_QUOTES, 'UTF-8');
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<title><?= $e($S['restaurant_name']) ?> - المنيو</title>
<link rel="manifest" href="manifest.webmanifest">
<meta name="theme-color" content="#0B120F">
<link rel="apple-touch-icon" href="app-192.png">
<style>
  * { box-sizing:border-box; margin:0; padding:0; }
  :root {
    --ink:#0B120F; --ink-2:#121D18; --emerald:#0E3B2E; --emerald-2:#072219;
    --gold:#C9A45C; --gold-soft:#F3E3B5; --champagne:#FBF4E4; --mist:#A8B5AA; --line:rgba(217,184,124,.28);
    --glass:rgba(251,244,228,.04);
    --serif:"Sakkal Majalla","Amiri","Traditional Arabic","Noto Naskh Arabic",Tahoma,serif;
  }
  html,body { min-height:100%; }
  body { font-family:var(--serif); color:var(--champagne); background:var(--ink); overflow-x:hidden; transition:background .8s,color .8s; }
  body::before { content:""; position:fixed; inset:0; z-index:-1; pointer-events:none; opacity:.5;
    background:radial-gradient(60vmax 50vmax at 50% -10%,rgba(28,74,56,.45),transparent 70%), radial-gradient(40vmax 40vmax at 100% 100%,rgba(217,184,124,.10),transparent 70%); }
  .glow { display:none; }

  /* الأجواء */
  body.theme-day { --ink:#F7F2E8; --ink-2:#FFFFFF; --emerald:#2E6B52; --emerald-2:#DDE8DF; --gold:#A8792C; --gold-soft:#7A5418; --champagne:#1F2A22; --mist:#5C6B5F; --line:rgba(168,121,44,.35); --glass:rgba(31,42,34,.04); }
  body.theme-day::before { background:radial-gradient(60vmax 50vmax at 50% -10%,rgba(46,107,82,.18),transparent 70%); }
  body.theme-party { --ink:#140A0E; --ink-2:#22121A; --emerald:#5E1B2E; --emerald-2:#2A0D16; --gold:#E9C46A; --gold-soft:#FFE6A6; --champagne:#FFF1DE; --mist:#CDB6A8; --line:rgba(233,196,106,.35); --glass:rgba(255,241,222,.05); }

  .view { display:none; min-height:100vh; padding:5vh 6vw 16vh; }
  .view.on { display:block; animation:fade 1s ease both; }

  /* الرأس */
  .hero { text-align:center; padding-top:3vh; }
  .logo-stage { position:relative; width:24vmin; height:24vmin; margin:0 auto; animation:logo-in 1.4s cubic-bezier(.2,.7,.2,1) both; }
  .logo-stage .frame { position:relative; width:100%; height:100%; border-radius:50%; padding:1vmin; background:var(--champagne); box-shadow:0 0 0 1px var(--gold), 0 0 0 7px var(--ink), 0 0 0 8px var(--gold), 0 30px 80px rgba(0,0,0,.45); overflow:hidden; }
  .logo-stage img { width:100%; height:100%; object-fit:contain; border-radius:50%; position:relative; z-index:1; }
  .logo-stage .frame::after { content:""; position:absolute; top:0; bottom:0; width:30%; left:-40%; background:linear-gradient(100deg,transparent,rgba(255,255,255,.55),transparent); animation:sheen 2.4s 1.2s ease-out 1 both; z-index:2; pointer-events:none; }
  @keyframes sheen { to { left:120%; } }
  @keyframes logo-in { from { opacity:0; transform:scale(.8); } to { opacity:1; transform:none; } }
  .hero h1 { margin-top:4vh; font-size:7vmin; font-weight:700; letter-spacing:.5px; color:var(--gold-soft); animation:rise 1s .3s ease both; }
  .hero .tag { font-size:3vmin; color:var(--mist); margin-top:.6vh; letter-spacing:2px; animation:rise 1s .5s ease both; }
  .hero .rule { width:14vmin; height:1px; margin:2.4vh auto; background:linear-gradient(90deg,transparent,var(--gold),transparent); }
  .clock { font-size:2.8vmin; color:var(--mist); direction:ltr; }
  .clock b { color:var(--gold); font-size:3.6vmin; font-weight:700; }

  .offers { display:flex; flex-wrap:wrap; gap:2vmin; justify-content:center; margin-top:3.5vh; }
  .offer { min-width:26vmin; padding:1.6vmin 3vmin; border:1px solid var(--line); background:var(--glass); text-align:center; }
  .offer.time { border-color:var(--gold); }
  .offer b { display:block; color:var(--gold); font-size:3.2vmin; font-weight:700; }
  .offer span { font-size:2.6vmin; color:var(--mist); }

  .features { display:grid; grid-template-columns:repeat(3,1fr); gap:0; margin:5vh auto 0; max-width:84vw; border-top:1px solid var(--line); border-bottom:1px solid var(--line); }
  .feat { padding:3vh 2.4vmin; text-align:center; }
  .feat + .feat { border-right:1px solid var(--line); }
  .feat .ic { color:var(--gold); font-size:3vmin; letter-spacing:4px; }
  .feat h3 { font-size:3.6vmin; color:var(--gold-soft); margin:1vmin 0 .6vmin; font-weight:700; }
  .feat p { font-size:2.6vmin; color:var(--mist); }

  .search { display:flex; flex-direction:column; align-items:center; gap:2vmin; margin:5vh auto 0; }
  .search input { width:min(88vw,640px); padding:1.4vh 3vmin; border:0; border-bottom:1px solid var(--gold); background:transparent; color:var(--champagne); font-family:var(--serif); font-size:3.4vmin; outline:none; text-align:center; }
  .chips { display:flex; flex-wrap:wrap; gap:1.2vmin; justify-content:center; }
  .chip { background:transparent; border:1px solid var(--line); color:var(--champagne); font-family:var(--serif); font-size:2.9vmin; padding:.6vh 2.4vmin; cursor:pointer; letter-spacing:.5px; transition:.3s; }
  .chip:hover { border-color:var(--gold); }
  .chip.on { background:var(--gold); color:var(--ink); border-color:var(--gold); }

  .sep { display:flex; align-items:center; gap:2vw; margin:7vh 0 3vh; font-size:4vmin; color:var(--gold-soft); font-weight:700; }
  .sep::after { content:""; flex:1; height:1px; background:linear-gradient(90deg,var(--gold),transparent); }

  /* الأقسام: بطاقات طويلة بترقيم */
  .cats { display:grid; grid-template-columns:repeat(auto-fill,minmax(32vmin,1fr)); gap:2.4vmin; counter-reset:c; }
  .cat { counter-increment:c; position:relative; height:38vmin; overflow:hidden; cursor:pointer; background:var(--emerald-2); border:1px solid var(--line); opacity:0; animation:rise .9s ease forwards; transition:border-color .4s; }
  .cat:hover { border-color:var(--gold); }
  .cat .bg { position:absolute; inset:0; background-size:cover; background-position:center; filter:saturate(.9) brightness(.62); transition:transform 1.6s,filter .6s; }
  .cat:hover .bg { transform:scale(1.06); filter:saturate(1) brightness(.78); }
  .cat .shade { position:absolute; inset:0; background:linear-gradient(180deg,transparent 30%,rgba(11,18,15,.96)); }
  .cat .num { position:absolute; top:2.2vmin; right:2.6vmin; font-size:4vmin; color:var(--gold); font-weight:700; }
  .cat .num::before { content:"0" counter(c); }
  .cat .count { position:absolute; top:2.4vmin; left:2.4vmin; font-size:2.6vmin; color:var(--mist); letter-spacing:1px; }
  .cat .label { position:absolute; bottom:0; right:0; left:0; padding:3vmin 3.2vmin; }
  .cat .label h3 { font-size:4.6vmin; color:var(--champagne); font-weight:700; }
  .cat .label small { display:block; margin-top:.4vmin; color:var(--gold); font-size:2.6vmin; letter-spacing:1px; }

  .row-scroll { display:flex; gap:2.4vmin; overflow-x:auto; padding:1vmin 0 2vmin; }
  .row-scroll .dish { flex:0 0 34vmin; }
  .ticker { margin-top:6vh; overflow:hidden; direction:ltr; mask-image:linear-gradient(90deg,transparent,#000 10%,#000 90%,transparent); }
  .track { display:flex; gap:2.4vmin; width:max-content; animation:scroll-x 60s linear infinite; }
  .tick { flex:0 0 auto; width:20vmin; height:24vmin; overflow:hidden; position:relative; background:var(--emerald-2) center/cover no-repeat; border:1px solid var(--line); cursor:pointer; }
  .tick .tn { position:absolute; left:0; right:0; bottom:0; padding:1vmin; background:rgba(11,18,15,.85); font-size:2.6vmin; text-align:center; direction:rtl; color:var(--champagne); }

  /* صفحة القسم */
  .topbar { display:flex; align-items:center; justify-content:space-between; gap:3vw; position:sticky; top:0; z-index:5; padding:2vh 0; margin-bottom:3vh; background:linear-gradient(180deg,var(--ink) 80%,transparent); }
  .back { background:transparent; color:var(--gold); border:1px solid var(--gold); font-family:var(--serif); font-size:3.4vmin; padding:1vh 3.4vmin; cursor:pointer; }
  .back:hover { background:var(--gold); color:var(--ink); }
  .topbar h2 { font-size:6.4vmin; color:var(--gold-soft); font-weight:700; }
  .items,.results { display:grid; grid-template-columns:repeat(auto-fill,minmax(34vmin,1fr)); gap:3.4vmin; }

  .dish { position:relative; background:var(--glass); border:1px solid var(--line); cursor:pointer; opacity:0; transform:translateY(24px); transition:opacity .8s,transform .8s cubic-bezier(.2,.7,.2,1),border-color .4s; }
  .dish.show { opacity:1; transform:none; }
  .dish:hover { border-color:var(--gold); }
  .dish .pic { width:100%; aspect-ratio:4/3; background:var(--emerald-2) center/cover no-repeat; position:relative; transition:transform 1.2s; }
  .dish:hover .pic { transform:scale(1.04); }
  .dish .tags { position:absolute; top:1.2vmin; right:1.2vmin; display:flex; gap:.8vmin; flex-wrap:wrap; }
  .dish .tags span { background:rgba(11,18,15,.85); padding:.4vmin 1.4vmin; font-size:2.6vmin; color:var(--champagne); border:1px solid var(--line); }
  .dish .txt { padding:2.2vmin 3vmin 1vmin; display:flex; justify-content:space-between; align-items:baseline; gap:2vmin; }
  .dish .name { font-size:4vmin; font-weight:700; line-height:1.3; color:var(--champagne); }
  .dish .price { font-size:4vmin; font-weight:700; color:var(--gold); white-space:nowrap; direction:ltr; }
  .dish .price small { font-size:2.3vmin; color:var(--mist); margin-left:.3vw; }
  .dish .dsc { padding:0 3vmin 1vmin; font-size:2.8vmin; color:var(--mist); line-height:1.5; }
  .add { display:block; width:calc(100% - 6vmin); margin:1.2vmin 3vmin 3vmin; background:transparent; color:var(--gold); border:1px solid var(--gold); padding:1vh 0; font-family:var(--serif); font-size:3.2vmin; cursor:pointer; transition:.3s; }
  .add:hover { background:var(--gold); color:var(--ink); }

  .modal { position:fixed; inset:0; z-index:50; display:none; align-items:center; justify-content:center; padding:4vmin; background:rgba(5,9,7,.82); backdrop-filter:blur(8px); }
  .modal.open { display:flex; animation:fade .4s ease both; }
  .card-big { width:min(92vw,1100px); max-height:90vh; overflow:auto; background:var(--ink-2); border:1px solid var(--gold); display:grid; grid-template-columns:1.2fr 1fr; animation:zoom .6s cubic-bezier(.2,.7,.2,1) both; }
  .card-big .big { min-height:55vh; background:var(--emerald-2) center/cover no-repeat; }
  .card-big .info { padding:5vmin 4.4vmin; display:flex; flex-direction:column; gap:2vmin; }
  .card-big .cat-name { color:var(--gold); font-size:3vmin; letter-spacing:2px; }
  .card-big h2 { font-size:6.4vmin; color:var(--champagne); line-height:1.2; font-weight:700; }
  .card-big .bigprice { font-size:6.4vmin; color:var(--gold); font-weight:700; direction:ltr; text-align:right; }
  .card-big .bigprice small { font-size:3vmin; color:var(--mist); }
  .card-big .desc { font-size:3.2vmin; color:var(--mist); line-height:1.7; }
  .card-big .pairs { font-size:3vmin; color:var(--champagne); border-top:1px solid var(--line); padding-top:1.4vmin; }
  .card-big .btns { margin-top:auto; display:flex; gap:2vmin; flex-wrap:wrap; }
  .card-big .btns button { font-family:var(--serif); font-size:3.2vmin; padding:1vh 4vmin; cursor:pointer; }
  .card-big .close { background:none; border:1px solid var(--line); color:var(--mist); }
  .card-big .addbig { background:var(--gold); border:1px solid var(--gold); color:var(--ink); font-weight:700; }

  .cartbtn { position:fixed; top:3vh; right:3vw; z-index:60; background:var(--gold); color:var(--ink); border:0; font-family:var(--serif); font-size:3.2vmin; font-weight:700; padding:1vh 3.4vmin; cursor:pointer; }
  .cartbtn .n { background:var(--ink); color:var(--gold); border-radius:50%; padding:0 1.2vmin; margin-right:1vmin; }
  .msgbtn { position:fixed; bottom:4vh; right:6vw; z-index:45; background:transparent; border:1px solid var(--gold); color:var(--gold); font-family:var(--serif); font-size:3.2vmin; padding:1.2vh 3.4vmin; cursor:pointer; }
  .msgbtn:hover { background:var(--gold); color:var(--ink); }
  .msgbox { position:fixed; inset:0; z-index:80; display:none; align-items:center; justify-content:center; background:rgba(5,9,7,.82); padding:4vmin; }
  .msgbox.open { display:flex; }
  .msgpanel { width:min(92vw,520px); max-height:86vh; overflow:auto; background:var(--ink-2); border:1px solid var(--gold); padding:4vmin; }
  .msgpanel h3 { color:var(--gold-soft); font-size:4.4vmin; margin-bottom:2vmin; }
  .msgpanel input, .msgpanel textarea { width:100%; background:transparent; border:0; border-bottom:1px solid var(--gold); color:var(--champagne); font-family:var(--serif); font-size:3.4vmin; padding:1vh 1vmin; outline:none; margin-bottom:2vmin; }
  .msgpanel textarea { min-height:12vh; resize:vertical; }
  .msgpanel .go { width:100%; background:var(--gold); color:var(--ink); border:0; padding:1.2vh 0; font-family:var(--serif); font-size:3.6vmin; font-weight:700; cursor:pointer; }
  .msgpanel .thread { margin-top:3vmin; display:grid; gap:1.4vmin; }
  .msgpanel .me { border:1px solid var(--line); padding:1.4vmin 2vmin; font-size:3vmin; }
  .msgpanel .rep { background:var(--glass); padding:1.4vmin 2vmin; font-size:3vmin; color:var(--gold-soft); }
  .msgpanel .x { float:left; background:none; border:0; color:var(--champagne); font-size:4vmin; cursor:pointer; }
  body.tv .msgbtn, body.tv .msgbox { display:none !important; }
  .trackbtn { position:fixed; top:12vh; left:3vw; z-index:45; background:transparent; border:1px solid var(--gold); color:var(--gold); font-family:var(--serif); font-size:3vmin; padding:.8vh 3vmin; cursor:pointer; }
  .trackbox { position:fixed; inset:0; z-index:85; display:none; align-items:center; justify-content:center; background:rgba(5,9,7,.85); padding:4vmin; }
  .trackbox.open { display:flex; }
  .trackpanel { width:min(92vw,520px); max-height:88vh; overflow:auto; background:var(--ink-2); border:1px solid var(--gold); padding:4vmin; }
  .trackpanel h3 { color:var(--gold-soft); font-size:4.4vmin; }
  .trackpanel .stt { color:var(--gold); font-size:3.6vmin; margin:1vmin 0; font-weight:700; }
  .trackpanel .drv { color:var(--mist); font-size:3vmin; }
  .trackpanel .th { margin:2vmin 0; display:grid; gap:1vmin; max-height:40vh; overflow:auto; }
  .trackpanel .th div { border:1px solid var(--line); padding:1vmin 1.6vmin; font-size:3vmin; }
  .trackpanel .th .c { background:var(--glass); }
  .trackpanel .rp { display:flex; gap:1vmin; }
  .trackpanel .rp input { flex:1; background:transparent; border:0; border-bottom:1px solid var(--gold); color:var(--champagne); font-family:var(--serif); font-size:3.2vmin; padding:1vh 1vmin; outline:none; }
  .trackpanel .rp button { background:var(--gold); color:var(--ink); border:0; font-family:var(--serif); font-size:3.2vmin; padding:0 3vmin; cursor:pointer; }
  .trackpanel .x { float:left; background:none; border:0; color:var(--champagne); font-size:4vmin; cursor:pointer; }
  .mood { position:fixed; top:3vh; left:3vw; z-index:60; background:transparent; border:1px solid var(--line); color:var(--champagne); font-family:var(--serif); font-size:3vmin; padding:.8vh 3vmin; cursor:pointer; }
  .mood:hover { border-color:var(--gold); color:var(--gold); }

  .drawer { position:fixed; top:0; bottom:0; right:0; width:min(94vw,440px); z-index:70; background:var(--ink-2); border-left:1px solid var(--gold); transform:translateX(110%); transition:transform .5s cubic-bezier(.2,.7,.2,1); display:flex; flex-direction:column; padding:3.4vmin; }
  .drawer.open { transform:none; }
  .drawer h3 { font-size:5vmin; color:var(--gold-soft); margin-bottom:2vmin; font-weight:700; }
  .drawer .lines { flex:1; overflow:auto; display:grid; gap:1.2vmin; align-content:start; }
  .line-it { display:grid; grid-template-columns:1fr auto; gap:1vmin; align-items:center; border-bottom:1px solid var(--line); padding:1.2vmin 0; font-size:3.2vmin; }
  .line-it .q { display:flex; align-items:center; gap:1vmin; grid-column:1/-1; justify-content:space-between; }
  .line-it .q button { width:4.6vmin; height:4.6vmin; border:1px solid var(--gold); background:none; color:var(--gold); cursor:pointer; font-size:3vmin; }
  .line-it .sub { color:var(--gold); direction:ltr; }
  .drawer .total { font-size:4.4vmin; margin:2.4vmin 0; display:flex; justify-content:space-between; color:var(--gold-soft); }
  .drawer input { width:100%; padding:1.2vh 2vmin; border:0; border-bottom:1px solid var(--gold); background:transparent; color:var(--champagne); font-family:var(--serif); font-size:3.4vmin; outline:none; }
  .drawer .send { margin-top:2vmin; width:100%; background:var(--gold); color:var(--ink); border:0; padding:1.4vh 0; font-family:var(--serif); font-size:3.8vmin; font-weight:700; cursor:pointer; }
  .drawer .close2 { position:absolute; top:2.4vmin; left:2.4vmin; background:none; border:0; color:var(--champagne); font-size:4vmin; cursor:pointer; }
  .modes { display:flex; gap:1vmin; margin-bottom:1.4vmin; }
  .mode { flex:1; background:transparent; border:1px solid var(--line); color:var(--champagne); font-family:var(--serif); font-size:3vmin; padding:.8vh 0; cursor:pointer; }
  .mode.on { background:var(--gold); color:var(--ink); border-color:var(--gold); }
  #deliveryBox input { width:100%; margin-bottom:1.2vmin; background:transparent; border:0; border-bottom:1px solid var(--gold); color:var(--champagne); font-family:var(--serif); font-size:3.2vmin; padding:1vh 1vmin; outline:none; }
  .wa { margin-top:1.2vmin; width:100%; background:#25D366; color:#fff; border:0; padding:1.2vh 0; font-family:var(--serif); font-size:3.4vmin; font-weight:700; cursor:pointer; }
  .wa.sms { background:transparent; color:var(--gold); border:1px solid var(--gold); margin-top:1vmin; }
  .msg { margin-top:1.4vmin; font-size:3vmin; text-align:center; min-height:3vh; color:var(--mist); }
  .toast { position:fixed; bottom:12vh; left:50%; transform:translateX(-50%) translateY(20px); z-index:90; background:var(--gold); color:var(--ink); padding:1vh 4vmin; font-size:3.2vmin; font-weight:700; opacity:0; transition:.4s; pointer-events:none; }
  .toast.on { opacity:1; transform:translateX(-50%); }

  .fab { position:fixed; left:6vw; bottom:4vh; z-index:40; background:transparent; color:var(--gold); border:1px solid var(--gold); font-family:var(--serif); font-size:3.4vmin; font-weight:700; padding:1.4vh 4.4vmin; cursor:pointer; transition:.3s; }
  .fab:hover { background:var(--gold); color:var(--ink); }
  .picker { position:fixed; left:6vw; bottom:12vh; z-index:40; width:min(88vw,500px); background:var(--ink-2); border:1px solid var(--gold); padding:3.2vmin; display:none; }
  .picker.open { display:block; animation:rise .5s ease both; }
  .picker { max-height:72vh; overflow:auto; position:fixed; }
  .picker h4 { font-size:3.8vmin; color:var(--gold-soft); margin-bottom:1.6vmin; font-weight:700; }
  .picker .opts { display:flex; flex-wrap:wrap; gap:1.2vmin; }
  .picker .opt { background:transparent; border:1px solid var(--line); color:var(--champagne); font-family:var(--serif); font-size:3vmin; padding:.8vh 3vmin; cursor:pointer; }
  .picker .opt.on,.picker .opt:hover { background:var(--gold); color:var(--ink); border-color:var(--gold); }
  .picker .res { margin-top:2vmin; }
  .picker .combo { border:1px solid var(--line); padding:1.6vmin 2.2vmin; font-size:3.1vmin; }
  .picker .combo .it { display:flex; justify-content:space-between; cursor:pointer; padding:.5vmin 0; border-bottom:1px dotted var(--line); }
  .picker .combo .sum { margin-top:1.2vmin; color:var(--gold); font-weight:700; direction:ltr; text-align:right; }
  .picker .combo .addc { margin-top:1.4vmin; width:100%; background:var(--gold); color:var(--ink); border:0; padding:.9vh 0; font-family:var(--serif); font-size:3.1vmin; font-weight:700; cursor:pointer; }

  .bubble { position:fixed; left:50%; transform:translateX(-50%); bottom:20vh; z-index:35; width:min(86vw,460px); pointer-events:none; background:var(--ink-2); border:1px solid var(--line); padding:2vmin 2.8vmin; font-size:3.2vmin; min-height:7vh; color:var(--champagne); }
  .bubble::before { content:"— "; color:var(--gold); }
  .bubble .cursor { display:inline-block; width:2px; height:1em; background:var(--gold); margin-right:2px; vertical-align:middle; animation:blink 1s steps(2) infinite; }
  .thanks { text-align:center; margin-top:9vh; font-size:3.6vmin; color:var(--gold); letter-spacing:2px; }
  .empty { text-align:center; padding:6vh 0; font-size:3.6vmin; color:var(--mist); grid-column:1/-1; }

  @keyframes rise { from { opacity:0; transform:translateY(18px); } to { opacity:1; transform:none; } }
  @keyframes fade { from { opacity:0; } to { opacity:1; } }
  @keyframes zoom { from { opacity:0; transform:scale(.96); } to { opacity:1; transform:none; } }
  @keyframes scroll-x { from { transform:translateX(0); } to { transform:translateX(50%); } }
  @keyframes blink { 50% { opacity:0; } }


  /* وضع شاشة التلفزيون: بدون أزرار، يتنقل لحاله بين الأقسام */
  body.tv .cartbtn, body.tv .mood, body.tv .fab, body.tv .picker, body.tv .bubble, body.tv .search, body.tv .drawer, body.tv .modal, body.tv .toast, body.tv .add, body.tv .ticker { display:none !important; }
  body.tv .view { padding:4vh 4vw 6vh; }
  body.tv .cat { height:62vh; }
  body.tv .cats { grid-template-columns:repeat(auto-fill,minmax(40vmin,1fr)); }
  body.tv .items { grid-template-columns:repeat(4,1fr); gap:3vmin; }
  body.tv .dish .name { font-size:4.4vmin; }
  body.tv .dish .price { font-size:4.6vmin; }
  body.tv .dish .dsc { display:none; }
  body.tv .thanks { font-size:4.6vmin; }


  /* شاشة افتتاحية بالشعار */
  #splash { position:fixed; inset:0; z-index:999; display:flex; flex-direction:column; align-items:center; justify-content:center; background:radial-gradient(circle at 50% 40%,#1E4D3A 0%,#0B120F 75%); transition:opacity .9s ease, visibility .9s; cursor:pointer; }
  #splash.hide { opacity:0; visibility:hidden; }
  #splash .sl { position:relative; width:min(54vmin,320px); height:min(54vmin,320px); border-radius:50%; padding:2.5vmin; background:#FBF4E4; overflow:hidden; box-shadow:0 0 0 2px #D9B87C,0 0 0 10px rgba(217,184,124,.22),0 30px 80px rgba(0,0,0,.5); animation:spIn 1.4s cubic-bezier(.2,.7,.2,1) both; }
  #splash .sl img { width:100%; height:100%; object-fit:contain; border-radius:50%; position:relative; z-index:1; }
  #splash .sl::after { content:""; position:absolute; top:0; bottom:0; left:-60%; width:35%; background:linear-gradient(100deg,transparent,rgba(255,255,255,.6),transparent); animation:spSheen 1.6s 1.1s ease-out 1 both; z-index:2; }
  #splash .nm { margin-top:4vh; color:#F1DEB5; font-family:var(--serif); font-size:min(6vmin,40px); animation:spUp 1s .8s ease both; opacity:0; }
  @keyframes spIn { from { opacity:0; transform:scale(.7) rotate(-8deg); } to { opacity:1; transform:none; } }
  @keyframes spSheen { to { left:120%; } }
  @keyframes spUp { from { opacity:0; transform:translateY(12px); } to { opacity:1; transform:none; } }

  /* شريط تنقل سفلي مثل التطبيق */
  .appnav { position:fixed; left:0; right:0; bottom:0; z-index:45; display:flex; justify-content:space-around; align-items:center; padding:8px 6px calc(8px + env(safe-area-inset-bottom,0px)); background:rgba(11,18,15,.96); border-top:1px solid var(--line); backdrop-filter:blur(10px); }
  .appnav button { flex:1; background:none; border:0; color:var(--muted); font-family:var(--serif); font-size:3vmin; display:flex; flex-direction:column; align-items:center; gap:2px; padding:6px 0; cursor:pointer; }
  .appnav button .ic { font-size:5vmin; line-height:1; }
  .appnav button.on { color:var(--gold); }
  .appnav .badge { position:absolute; margin-top:-2px; margin-right:6vmin; background:var(--gold); color:var(--ink); border-radius:50%; padding:0 1.2vmin; font-size:2.4vmin; font-weight:700; }
  body.hasnav .view { padding-bottom:14vh; }
  body.hasnav .cartbtn, body.hasnav .msgbtn, body.hasnav .fab { display:none !important; }
  body.hasnav .mood { top:auto; bottom:11vh; left:4vw; }
  body.hasnav .topbar { top:0; }
  .appnav + .picker { bottom:12vh; }

  /* ترتيب وتنسيق نسخة التطبيق */
  body.hasnav .hero { padding-top:6vh; padding-bottom:2vh; }
  body.hasnav .hero .logo-stage { margin-top:2vh; }
  body.hasnav .trackBtnTop, body.hasnav #trackBtn2 { display:none !important; }
  body.hasnav .mood { position:static !important; display:inline-block; margin:2.4vh auto 0; border-radius:40px; padding:.9vh 4vmin; background:var(--glass); }
  body.hasnav .features { margin-top:5vh; }
  body.hasnav .sep { margin:6vh 0 3vh; }
  body.hasnav .cats { gap:3vmin; }
  body.hasnav .view { padding-left:5vw; padding-right:5vw; }
  .appnav { box-shadow:0 -8px 30px rgba(0,0,0,.35); }
  .appnav button .ic { filter:drop-shadow(0 2px 4px rgba(0,0,0,.3)); }

  .appnav button .ic svg { width:6vmin; height:6vmin; stroke:currentColor; fill:none; stroke-width:1.8; stroke-linecap:round; stroke-linejoin:round; display:block; margin:0 auto; }
  .appnav button { font-size:2.8vmin; }
  .appnav button.on .ic svg { stroke:var(--gold); }
  body.hasnav .logo-stage { width:min(58vw,240px); height:min(58vw,240px); }
  body.hasnav .hero h1 { font-size:clamp(26px,7.5vw,40px); line-height:1.4; padding:0 4vw; white-space:normal; word-break:keep-all; }
  #splash .sl { animation:spIn 1.9s cubic-bezier(.2,.8,.2,1) both; box-shadow:0 0 0 2px #D9B87C,0 0 0 12px rgba(217,184,124,.25),0 0 90px rgba(217,184,124,.45),0 30px 80px rgba(0,0,0,.5); }
  #splash .nm { font-size:min(7vmin,46px); letter-spacing:1px; }


  .loc-btn { width:100%; margin:1vmin 0 1.2vmin; border:1px solid var(--gold); border-radius:10px; background:rgba(224,164,88,.12); color:var(--gold-soft); padding:1.2vh 2vmin; font:700 3.1vmin Tahoma,Arial; cursor:pointer; }
  .loc-btn:disabled { opacity:.65; cursor:wait; }
  .loc-btn:disabled { opacity:.65; cursor:wait; }
  body.hasnav .trackbtn, body.hasnav .trackbtn2 { display:none !important; }

  /* ===== دخول المنيو الاحترافي ===== */
  .logo-stage { animation:logoGlow 2.6s cubic-bezier(.2,.7,.2,1) both !important; }
  @keyframes logoGlow {
    0%   { opacity:0; filter:drop-shadow(0 0 0 rgba(224,164,88,0)); }
    55%  { opacity:1; filter:drop-shadow(0 0 46px rgba(224,164,88,.9)); }
    100% { opacity:1; filter:drop-shadow(0 0 16px rgba(224,164,88,.35)); }
  }
  .logo-stage .frame::after { display:none !important; }
  .cat .bg { animation:photoIn 1.6s ease both; }
  @keyframes photoIn { from { transform:scale(1.18); filter:blur(8px) saturate(.7); } to { transform:scale(1); filter:none; } }
  .cat.steam::before { content:""; position:absolute; left:50%; top:4%; width:44%; height:38%; transform:translateX(-50%); z-index:3; pointer-events:none;
    background:radial-gradient(ellipse at center,rgba(255,255,255,.6),rgba(255,255,255,0) 70%); filter:blur(5px); animation:steam 3.6s ease-in-out infinite; }
  @keyframes steam { 0%,100% { opacity:.2; transform:translate(-50%,0) scale(1); } 50% { opacity:.65; transform:translate(-50%,-14%) scale(1.08); } }
  .offers > *, .features > * { animation:rise .9s ease both; }
  .offers > *:nth-child(1), .features > *:nth-child(1) { animation-delay:.9s; }
  .offers > *:nth-child(2), .features > *:nth-child(2) { animation-delay:1.1s; }
  .offers > *:nth-child(3), .features > *:nth-child(3) { animation-delay:1.3s; }
  .features > *:nth-child(4) { animation-delay:1.5s; }
  .sep { animation:rise .8s 1.4s ease both; }

  /* ===== الشكل الجديد: خلفية كريمية، بطاقات أقسام بالصور، شريط تنقل أخضر ===== */
  body { background:#F7F1E6 !important; color:#3b2412 !important; }
  .view { background:transparent; }
  .hero h1 { color:#6d3f14 !important; font-weight:800; }
  .hero .rule { background:linear-gradient(90deg,transparent,#b9772e,transparent) !important; }
  .logo-stage .frame { background:#FBF6EC !important; box-shadow:0 0 0 2px #c8923f, 0 18px 40px rgba(80,50,20,.25) !important; }
  .sep { color:#6d3f14 !important; }
  .sep::before, .sep::after { background:#c8923f !important; }
  .cats { grid-template-columns:repeat(3,1fr) !important; gap:2.6vw !important; }
  .cat { display:flex !important; flex-direction:column !important; height:auto !important; opacity:1 !important; background:#fffdf8 !important;
         border:1.5px solid #d9a45c !important; border-radius:16px !important; box-shadow:0 6px 16px rgba(80,50,20,.12); overflow:hidden; }
  .cat .bg { position:relative !important; inset:auto !important; height:24vw; min-height:88px; border-radius:0; }
  .cat .shade, .cat .count, .cat .num { display:none !important; }
  .cat .label { position:relative !important; padding:1vh 2vw 1.2vh !important; background:#fffdf8; display:flex; align-items:center; justify-content:space-between; gap:6px; }
  .cat .label h3 { color:#3b2412 !important; font-size:3.4vmin !important; font-weight:700; margin:0; }
  .cat .label small { display:none !important; }
  .cat .label h3::after { content:"›"; display:inline-grid; place-items:center; width:5vmin; height:5vmin; margin-right:1.5vw; border-radius:50%; background:#e8600f; color:#fff; font-size:4vmin; line-height:1; }
  .cat .label h3 { display:flex; align-items:center; justify-content:space-between; width:100%; }
  .featRow, .features { color:#3b2412; }
  .feat { background:#fffdf8 !important; border:1px solid #e0c9a8 !important; color:#3b2412; }
  .feat h3, .feat p { color:#3b2412 !important; }
  .offer { background:#fffdf8 !important; border:1px solid #c8923f !important; color:#3b2412 !important; }
  .appnav { background:#16352b !important; border-top:0 !important; box-shadow:0 -6px 24px rgba(0,0,0,.25); padding-top:10px !important; }
  .appnav button { color:#d7c7a8 !important; }
  .appnav button.on { color:#ff8a2a !important; }
  .appnav button.on .ic svg { stroke:#ff8a2a !important; }
  .appnav button .ic svg { stroke:#d7c7a8; }
  body.hasnav .view { padding-bottom:16vh; }
  /* ===== مطابقة التصميم: خلفية زخرفية، أيقونات أعلى، شارة المنيو، شريط العروض ===== */
  body { background-color:#F7F1E6 !important; background-image: url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='420' height='420' viewBox='0 0 420 420' fill='none' stroke='%23c8923f' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><g transform='translate(20,20)'><path d='M30 70 C10 70 10 40 30 36 C28 16 58 8 66 26 C78 6 104 16 98 38 C118 40 118 70 98 70 Z'/><path d='M34 70 V92 H94 V70'/></g><g transform='translate(250,40) rotate(20)'><path d='M0 100 C20 60 40 30 70 0'/><path d='M22 62 C10 60 4 48 6 36 C20 40 28 48 22 62 Z'/><path d='M40 42 C52 40 60 30 60 18 C46 20 38 30 40 42 Z'/><path d='M52 22 C60 18 66 10 66 2 C56 4 52 12 52 22 Z'/></g><g transform='translate(40,230)'><path d='M0 60 Q60 20 120 60'/><path d='M10 60 H110'/><path d='M60 20 V8'/><circle cx='60' cy='6' r='4'/></g><g transform='translate(260,250)'><path d='M0 40 Q40 0 80 40 Z'/><path d='M-10 40 H90'/><path d='M40 -8 V0'/></g></svg>") !important; background-size:420px 420px !important; background-repeat:repeat !important; }
  .topicons { position:relative; display:flex; justify-content:space-between; align-items:center; padding:4vh 4vw 0; z-index:2; }
  .topicons .bell { position:relative; width:9vmin; height:9vmin; color:#6d3f14; }
  .topicons .bell .dot { position:absolute; top:-3px; right:-3px; min-width:4.6vmin; height:4.6vmin; border-radius:50%; background:#e8600f; color:#fff; font-size:2.6vmin; display:grid; place-items:center; font-weight:700; }
  .topicons .burger { display:flex; flex-direction:column; gap:1vmin; width:9vmin; }
  .topicons .burger i { display:block; height:.9vmin; background:#6d3f14; border-radius:2px; }
  .menuPill { display:inline-flex; align-items:center; gap:2vmin; margin:4vh auto 2vh; padding:1.6vh 4vmin; border-radius:40px; background:#16352b; color:#fff7e6; font-size:3.4vmin; font-weight:700; box-shadow:0 8px 18px rgba(22,53,43,.3); }
  .menuPill::after { content:""; width:4px; height:4vmin; background:linear-gradient(#ff8a2a,#ff8a2a) no-repeat; }
  .menuWrap { text-align:center; }
  .offerBanner { display:flex; align-items:center; justify-content:space-between; width:min(92vw,560px); margin:3vh auto 14vh; padding:2.2vh 5vmin; border-radius:40px; border:1.5px solid #c8923f; background:linear-gradient(90deg,#fff3dc,#fffaf0); color:#6d3f14; font-size:3.4vmin; font-weight:700; cursor:pointer; }
  .offerBanner .gift { font-size:6vmin; }

  /* ===== مميزات صغيرة بجانب الشعار ===== */
  .features { display:flex !important; flex-wrap:wrap; justify-content:center; gap:1.2vmin !important; margin:1.6vh auto 2.4vh !important; grid-template-columns:none !important; }
  .feat { flex:0 0 auto !important; padding:.9vh 3.4vmin !important; border:1px solid #c8923f !important; background:#fffdf8 !important; border-radius:30px !important; min-height:0 !important; }
  .feat .ic { display:none !important; }
  .feat h3 { font-size:3vmin !important; margin:0 !important; color:#6d3f14 !important; }
  .feat p, .feat .desc, .feat small { display:none !important; }

  /* الشعار ثابت بدون أي حركة دخول أو إضاءة */
  .logo-stage, .logo-stage * { animation:none !important; transition:none !important; }
  .logo-stage { opacity:1 !important; filter:none !important; }

  /* لون فاخر: زمرد عميق + ذهب ملكي */
  :root { --ink:#06150F; --ink-2:#0C2219; --gold:#C9A45C; --gold-soft:#F3E3B5; }
  body { background:linear-gradient(180deg,#06150F 0%,#0C2219 60%,#06150F 100%) !important; }
  .cat { border:1px solid #C9A45C !important; box-shadow:0 10px 26px rgba(0,0,0,.45) !important; }
  .appnav { background:linear-gradient(180deg,#0E3B2E,#072219) !important; border-top:1px solid #C9A45C !important; }

  @media (max-width:700px) { .cats { grid-template-columns:repeat(3,1fr) !important; } .cat .label h3 { font-size:3.2vmin !important; } }

  @media (max-width:700px) {
    .view { padding:3vh 5vw 16vh; }
    .logo-stage { width:46vw; height:46vw; }
    .hero h1 { font-size:9vw; }
    .features { grid-template-columns:1fr; }
    .feat + .feat { border-right:0; border-top:1px solid var(--line); }
    .cats { grid-template-columns:1fr 1fr; gap:3vw; }
    .cat { height:50vw; }
    .cat .label h3 { font-size:5vw; }
    .tick { width:38vw; height:44vw; }
    .items,.results { grid-template-columns:1fr 1fr; gap:3vw; }
    .dish .name { font-size:4vw; } .dish .price { font-size:4.2vw; }
    .card-big { grid-template-columns:1fr; }
    .card-big .big { min-height:40vh; }
    .bubble { font-size:4vw; bottom:16vh; }
    .fab { font-size:4.4vw; bottom:2vh; left:3vw; }
    .picker { bottom:11vh; left:3vw; }
    .cartbtn { font-size:4vw; }
  }
  input,select,textarea,button{font-size:16px}
  html,body{overflow-x:hidden}

/* Dream City: clean layout matching the supplied original mockup */
body { background:#fbf3e2 !important; color:#17372a !important; }
body::before { display:none !important; }
.view { padding:1vh 4vw 14vh !important; }
.topicons { padding:1.4vh 2vw 1vh !important; }
.topicons .bell { color:#6d3f14 !important; }
.topicons .burger i { background:#6d3f14 !important; }
.hero { padding-top:1vh !important; }
.logo-stage { width:45vw !important; height:45vw !important; max-width:280px !important; max-height:280px !important; margin:0 auto 1vh !important; }
.logo-stage .frame { padding:0 !important; background:transparent !important; border:0 !important; border-radius:0 !important; box-shadow:none !important; overflow:visible !important; }
.logo-stage img { width:100% !important; height:100% !important; object-fit:contain !important; border-radius:0 !important; }
.hero h1 { color:#6d3f14 !important; font-size:7vw !important; font-weight:800 !important; margin:.5vh auto 1vh !important; }
.hero .rule { display:block !important; margin:1vh auto 2vh !important; border-color:#c89a4b !important; }
.hero .offers, .hero .clock { display:none !important; }
.features { display:none !important; }
.search { margin:1.5vh auto 2vh !important; }
.search input { border:1px solid #d8bd83 !important; border-radius:30px !important; background:#fffaf0 !important; color:#273b30 !important; }
.chips { display:none !important; }
.menuWrap { text-align:right !important; margin:1.5vh 0 1vh !important; }
.menuPill { display:inline-flex !important; margin:0 !important; background:#153b2c !important; color:#fff7e8 !important; border:1px solid #d8bd83 !important; border-radius:35px !important; padding:1.3vh 5vw !important; font-size:4.2vw !important; box-shadow:0 3px 10px rgba(55,39,15,.15) !important; }
#mainBlocks .sep, #mainBlocks .row-scroll, #mainBlocks .ticker { display:none !important; }
#mainBlocks .cats { display:grid !important; grid-template-columns:repeat(3,minmax(0,1fr)) !important; gap:2.5vw !important; margin:1.5vh 0 2vh !important; }
#mainBlocks .cat { height:29vw !important; min-height:0 !important; border:1px solid #d6b574 !important; border-radius:15px !important; background:#fff8e9 !important; box-shadow:0 3px 8px rgba(64,45,18,.12) !important; overflow:hidden !important; opacity:1 !important; animation:none !important; }
#mainBlocks .cat .bg { position:absolute !important; inset:0 0 28% !important; background-size:cover !important; background-position:center !important; filter:none !important; }
#mainBlocks .cat .shade { position:absolute !important; inset:72% 0 0 !important; background:#fff5e3 !important; }
#mainBlocks .cat .num, #mainBlocks .cat .count { display:none !important; }
#mainBlocks .cat .label { position:absolute !important; inset:auto 0 0 !important; height:28% !important; padding:0 1vw !important; display:flex !important; align-items:center !important; justify-content:center !important; }
#mainBlocks .cat .label h3 { color:#18392b !important; font-size:3.6vw !important; font-weight:800 !important; white-space:nowrap !important; }
#mainBlocks .cat .label small { display:none !important; }
.offerBanner { display:flex !important; width:100% !important; margin:2vh auto 13vh !important; padding:2vh 4vw !important; border-radius:35px !important; border:1px solid #c99a4b !important; background:#fff0d2 !important; color:#70440e !important; font-size:5vw !important; }
.appnav { background:#10392b !important; border-top:1px solid #c99a4b !important; }
.appnav button { color:#f8f0dd !important; }
.appnav button.on { color:#ff8a21 !important; }
body.hasnav .view { padding-bottom:14vh !important; }
@media (min-width:700px) {
 .view { max-width:900px; margin:auto; }
 #mainBlocks .cat { height:190px !important; }
 #mainBlocks .cat .label h3 { font-size:20px !important; }
 .logo-stage { width:250px !important; height:250px !important; }
}


/* Large rotating food photo directly below search, as requested */
.dc-hero-slider{position:relative;width:100%;height:52vw;max-height:340px;min-height:205px;margin:2vh auto 2.5vh;border:1.5px solid #d4b36f;border-radius:22px;overflow:hidden;background:#103729;box-shadow:0 5px 16px rgba(52,38,15,.16)}
.dc-hero-slider .dc-slide{position:absolute;inset:0;opacity:0;transition:opacity .8s ease}
.dc-hero-slider .dc-slide.active{opacity:1}
.dc-hero-slider .dc-slide img{width:100%;height:100%;object-fit:cover;display:block}
.dc-hero-slider .dc-slide:after{content:"";position:absolute;inset:0;background:linear-gradient(90deg,rgba(7,40,27,.82),rgba(7,40,27,.28) 55%,transparent)}
.dc-hero-slider .dc-slide-copy{position:absolute;z-index:2;top:50%;left:5%;transform:translateY(-50%);width:52%;color:#fff8e8;text-align:right;direction:rtl}
.dc-hero-slider .dc-slide-copy strong{display:block;font-size:clamp(20px,5vw,34px);font-weight:800;line-height:1.35}
.dc-hero-slider .dc-slide-copy span{display:block;margin-top:7px;font-size:clamp(13px,3.2vw,19px)}
.dc-hero-slider .dc-slide-dots{position:absolute;z-index:3;bottom:12px;left:0;right:0;display:flex;justify-content:center;gap:9px}
.dc-hero-slider .dc-slide-dots i{width:9px;height:9px;border-radius:50%;background:#fff;opacity:.65}
.dc-hero-slider .dc-slide-dots i.active{width:25px;border-radius:9px;background:#ff8a25;opacity:1}
@media(min-width:700px){.dc-hero-slider{height:300px}}


/* ===== DREAM CITY PREMIUM BLACK / GOLD APP REDESIGN ===== */
:root{--ink:#090a0b;--ink-2:#171819;--emerald:#252525;--emerald-2:#202122;--gold:#ff9d00;--gold-soft:#ffc04d;--champagne:#fff7e9;--mist:#c5bdb1;--line:rgba(255,157,0,.30);--glass:rgba(255,255,255,.055)}
html,body{background:#090a0b!important;color:#fff7e9!important}
body::before{display:block!important;opacity:1!important;background:radial-gradient(ellipse at 50% -10%,rgba(255,157,0,.13),transparent 48%),radial-gradient(ellipse at 100% 80%,rgba(255,105,0,.07),transparent 42%)!important}
.view{max-width:980px;margin:0 auto;padding:12px 16px 120px!important}
.topicons{padding:12px 4px 6px!important}.topicons .bell{color:#ffad19!important}.topicons .burger i{background:#ffad19!important}
.hero{padding-top:8px!important}.logo-stage{width:clamp(108px,27vw,190px)!important;height:clamp(108px,27vw,190px)!important;margin:0 auto 8px!important}
.logo-stage .frame{background:#141414!important;border:2px solid #ffad19!important;border-radius:50%!important;padding:5px!important;box-shadow:0 0 0 5px #090a0b,0 0 0 6px rgba(255,157,0,.55),0 15px 45px #000!important;overflow:hidden!important}
.logo-stage img{border-radius:50%!important;object-fit:contain!important}
.hero h1{color:#ffb52e!important;font-size:clamp(25px,7vw,42px)!important;margin:8px auto 4px!important;text-shadow:0 2px 18px rgba(255,157,0,.18)}
.hero .rule{margin:10px auto 14px!important;background:linear-gradient(90deg,transparent,#ff9d00,transparent)!important}
.hero .offers{margin:10px auto!important}.offer{background:linear-gradient(135deg,#211b13,#111)!important;border:1px solid var(--line)!important;border-radius:14px!important}.offer b{color:#ffad19!important}
.search{margin:14px auto 16px!important;gap:8px!important}.search input{width:100%!important;max-width:680px!important;text-align:right!important;padding:13px 18px!important;border:1px solid rgba(255,157,0,.4)!important;border-radius:30px!important;background:#171819!important;color:#fff!important;font-size:16px!important;box-shadow:0 6px 20px rgba(0,0,0,.25)}.search input::placeholder{color:#a99f91}
.chips{display:flex!important;gap:7px!important;overflow-x:auto!important;flex-wrap:nowrap!important;justify-content:flex-start!important;width:100%;padding:4px 0}.chip{white-space:nowrap;border-radius:30px!important;padding:7px 14px!important;font-size:14px!important;background:#171819!important}.chip.on,.chip:hover{background:#ff9d00!important;color:#111!important;border-color:#ff9d00!important}
.dc-hero-slider{height:clamp(190px,55vw,340px)!important;min-height:190px!important;margin:14px auto 22px!important;border:1px solid #ff9d00!important;border-radius:22px!important;background:#171819!important;box-shadow:0 12px 35px rgba(0,0,0,.45)!important}
.dc-hero-slider .dc-slide:after{background:linear-gradient(90deg,rgba(0,0,0,.82),rgba(0,0,0,.28) 65%,transparent)!important}.dc-hero-slider .dc-slide-copy{left:5%;right:5%;width:55%;color:#fff7e9!important}.dc-hero-slider .dc-slide-copy strong{font-size:clamp(20px,5.6vw,36px)!important}.dc-hero-slider .dc-slide-copy span{color:#ffd17b!important}
.features{display:none!important}#mainBlocks .sep{display:flex!important;color:#ffc04d!important;font-size:clamp(21px,5vw,30px)!important;margin:26px 0 14px!important}#mainBlocks .row-scroll{display:flex!important;gap:12px!important;padding-bottom:12px!important}#mainBlocks .row-scroll .dish{flex:0 0 66%!important;max-width:260px}
.menuWrap{text-align:right!important;margin:20px 0 10px!important}.menuPill{display:inline-flex!important;margin:0!important;background:linear-gradient(135deg,#ffb21b,#ff8500)!important;color:#17110a!important;border:0!important;border-radius:30px!important;padding:10px 22px!important;font-size:18px!important;box-shadow:0 6px 20px rgba(255,145,0,.2)!important}
#mainBlocks .cats{display:grid!important;grid-template-columns:repeat(3,minmax(0,1fr))!important;gap:12px!important;margin:14px 0 22px!important}
#mainBlocks .cat{height:auto!important;aspect-ratio:1/1!important;min-height:0!important;border:1px solid rgba(255,157,0,.38)!important;border-radius:18px!important;background:#171819!important;box-shadow:0 8px 22px rgba(0,0,0,.32)!important;overflow:hidden!important}
#mainBlocks .cat .bg{inset:0!important;height:auto!important;filter:brightness(.72) saturate(1.08)!important;transition:transform .5s!important}.cat:hover .bg{transform:scale(1.06)!important}
#mainBlocks .cat .shade{inset:35% 0 0!important;background:linear-gradient(180deg,transparent,rgba(0,0,0,.92))!important}
#mainBlocks .cat .num,#mainBlocks .cat .count{display:none!important}
#mainBlocks .cat .label{inset:auto 0 0!important;height:auto!important;padding:10px 5px!important;display:flex!important;justify-content:center!important;background:transparent!important}
#mainBlocks .cat .label h3{color:#fff!important;font-size:clamp(12px,3.2vw,17px)!important;font-weight:800!important;white-space:normal!important;text-align:center!important;text-shadow:0 2px 8px #000}
#mainBlocks .cat .label h3::after{display:none!important}#mainBlocks .cat .label small{display:none!important}
.items,.results{grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:12px!important}
.dish{background:linear-gradient(155deg,#202122,#111213)!important;border:1px solid rgba(255,157,0,.25)!important;border-radius:17px!important;overflow:hidden!important;box-shadow:0 8px 24px rgba(0,0,0,.32)!important}
.dish .pic{aspect-ratio:1.18/1!important}.dish .txt{padding:10px 11px 5px!important;display:block!important}.dish .name{font-size:clamp(14px,3.8vw,19px)!important;color:#fff7e9!important}.dish .price{font-size:clamp(15px,4vw,20px)!important;color:#ffad19!important;margin-top:5px!important;text-align:right!important}.dish .dsc{padding:0 11px 11px!important;color:#bdb4a7!important;font-size:13px!important}
.card-big{background:#171819!important;border:1px solid #ff9d00!important;border-radius:22px!important;overflow:hidden!important}.card-big .big{background-color:#222!important}.card-big h2{color:#fff!important}.card-big .bigprice{color:#ffad19!important}.card-big .addbig,.drawer .send{background:linear-gradient(135deg,#ffb21b,#ff8500)!important;color:#17110a!important;border-radius:12px!important}.card-big .close{border-radius:12px!important}
.drawer{background:#121314!important;border-left:1px solid #ff9d00!important}.drawer h3,.drawer .total{color:#ffbd45!important}.drawer .send{font-weight:800!important}.line-it{border-color:rgba(255,157,0,.2)!important}
.appnav{background:rgba(14,15,16,.97)!important;border-top:1px solid rgba(255,157,0,.4)!important;box-shadow:0 -8px 30px rgba(0,0,0,.55)!important;backdrop-filter:blur(18px)!important;padding:9px 6px calc(9px + env(safe-area-inset-bottom,0px))!important}
.appnav button{color:#aaa196!important;font-size:12px!important}.appnav button.on{color:#ffad19!important}.appnav button .ic svg{stroke:currentColor!important;width:23px!important;height:23px!important}
.cartbtn{background:linear-gradient(135deg,#ffb21b,#ff8500)!important;color:#15110a!important;border-radius:30px!important;box-shadow:0 5px 18px rgba(255,145,0,.25)!important}
.offerBanner{background:linear-gradient(100deg,#2a1d0c,#171819)!important;color:#ffc04d!important;border:1px solid rgba(255,157,0,.5)!important;border-radius:16px!important;margin-bottom:5vh!important}
.thanks{color:#ffad19!important}.sep::after{background:linear-gradient(90deg,#ff9d00,transparent)!important}
@media(max-width:420px){.view{padding-left:12px!important;padding-right:12px!important}#mainBlocks .cats{gap:9px!important}.items,.results{gap:9px!important}.dish .txt{padding:8px!important}.dish .dsc{padding:0 8px 9px!important}}
@media(min-width:700px){.view{padding-left:26px!important;padding-right:26px!important}#mainBlocks .cats{grid-template-columns:repeat(4,minmax(0,1fr))!important}.items,.results{grid-template-columns:repeat(3,minmax(0,1fr))!important}}


/* ===== FINAL PREMIUM APP HOME: black / amber, inspired by the approved concept ===== */
:root{--ink:#08090b;--ink-2:#171819;--emerald:#262626;--emerald-2:#202123;--gold:#ffa500;--gold-soft:#ffc34d;--champagne:#fff8ed;--mist:#bcb3a6;--line:rgba(255,165,0,.32);--glass:rgba(255,255,255,.055)}
html,body{background:#08090b!important;color:#fff8ed!important;font-family:Tahoma,Arial,sans-serif!important}
body::before{background:radial-gradient(ellipse at 50% -8%,rgba(255,165,0,.15),transparent 48%),radial-gradient(ellipse at 100% 85%,rgba(255,95,0,.08),transparent 42%)!important;opacity:1!important}
.view{max-width:760px!important;margin:0 auto!important;padding:10px 15px 112px!important}
.topicons{padding:10px 3px 4px!important}.topicons .bell{color:#ffad19!important}.topicons .burger i{background:#ffad19!important}
.hero{padding-top:4px!important}.logo-stage{width:clamp(86px,22vw,145px)!important;height:clamp(86px,22vw,145px)!important;margin:0 auto 5px!important}
.logo-stage .frame{background:#151515!important;border:2px solid #ffa500!important;border-radius:50%!important;padding:4px!important;box-shadow:0 0 0 4px #08090b,0 0 0 5px rgba(255,165,0,.55),0 12px 35px #000!important}
.logo-stage img{border-radius:50%!important;object-fit:contain!important}.hero h1{font-size:clamp(23px,6vw,35px)!important;color:#ffb52e!important;margin:5px auto 3px!important;text-shadow:0 2px 16px rgba(255,165,0,.2)}
.hero .rule{margin:7px auto 10px!important;background:linear-gradient(90deg,transparent,#ffa500,transparent)!important}.hero .offers{margin:8px auto!important}.offer{background:linear-gradient(135deg,#241b10,#111)!important;border:1px solid var(--line)!important;border-radius:13px!important}.offer b{color:#ffb52e!important}
.dc-hero-slider{height:clamp(205px,60vw,330px)!important;min-height:205px!important;margin:12px auto 14px!important;border:1px solid #ffa500!important;border-radius:22px!important;background:#171819!important;box-shadow:0 12px 32px rgba(0,0,0,.5)!important}
.dc-hero-slider .dc-slide:after{background:linear-gradient(90deg,rgba(0,0,0,.84),rgba(0,0,0,.25) 72%,transparent)!important}.dc-hero-slider .dc-slide-copy{left:5%!important;right:5%!important;width:62%!important;color:#fff8ed!important}.dc-hero-slider .dc-slide-copy strong{font-size:clamp(21px,6vw,34px)!important}.dc-hero-slider .dc-slide-copy span{color:#ffd27c!important}
.search{margin:10px auto 12px!important;gap:7px!important}.search input{width:100%!important;max-width:100%!important;text-align:right!important;padding:12px 17px!important;border:1px solid rgba(255,165,0,.42)!important;border-radius:30px!important;background:#171819!important;color:#fff!important;font-size:16px!important}.search input::placeholder{color:#aaa196!important}
.chips{display:flex!important;overflow-x:auto!important;flex-wrap:nowrap!important;justify-content:flex-start!important;width:100%!important}.chip{white-space:nowrap!important;border-radius:25px!important;background:#171819!important;color:#eee!important}.chip.on{background:#ffa500!important;color:#111!important}
.dc-quick-actions{display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:9px!important;margin:12px 0 18px!important}.dc-quick-actions button{min-height:66px!important;border:1px solid rgba(255,165,0,.32)!important;border-radius:16px!important;background:linear-gradient(145deg,#292019,#171819)!important;color:#fff7e8!important;font:700 15px Tahoma,Arial,sans-serif!important;box-shadow:0 6px 18px rgba(0,0,0,.3)!important}.dc-quick-actions button span{display:block;font-size:22px!important;margin-bottom:4px!important;color:#ffad19!important}
.features{display:none!important}.menuWrap{text-align:right!important;margin:18px 0 10px!important}.menuPill{display:inline-flex!important;margin:0!important;background:linear-gradient(135deg,#ffb51b,#ff8500)!important;color:#17110a!important;border:0!important;border-radius:28px!important;padding:10px 22px!important;font-size:18px!important;font-weight:800!important}
#mainBlocks .sep{display:flex!important;color:#ffc04d!important;font-size:22px!important;margin:24px 0 13px!important}#mainBlocks .row-scroll{display:flex!important;gap:11px!important}#mainBlocks .row-scroll .dish{flex:0 0 68%!important;max-width:260px!important}
#mainBlocks .cats{display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:11px!important;margin:12px 0 20px!important}#mainBlocks .cat{height:auto!important;aspect-ratio:1.2/1!important;border:1px solid rgba(255,165,0,.38)!important;border-radius:17px!important;background:#171819!important;box-shadow:0 8px 20px rgba(0,0,0,.35)!important;overflow:hidden!important}#mainBlocks .cat .bg{inset:0!important;height:auto!important;filter:brightness(.72) saturate(1.08)!important}#mainBlocks .cat .shade{inset:32% 0 0!important;background:linear-gradient(180deg,transparent,rgba(0,0,0,.94))!important}#mainBlocks .cat .num,#mainBlocks .cat .count{display:none!important}#mainBlocks .cat .label{inset:auto 0 0!important;height:auto!important;padding:10px 6px!important;display:flex!important;justify-content:center!important;background:transparent!important}#mainBlocks .cat .label h3{color:#fff!important;font-size:clamp(13px,3.6vw,18px)!important;font-weight:800!important;text-align:center!important;text-shadow:0 2px 8px #000!important;white-space:normal!important}#mainBlocks .cat .label small{display:none!important}
.items,.results{grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:10px!important}.dish{background:linear-gradient(155deg,#202122,#111213)!important;border:1px solid rgba(255,165,0,.25)!important;border-radius:16px!important;overflow:hidden!important;box-shadow:0 8px 22px rgba(0,0,0,.34)!important}.dish .pic{aspect-ratio:1.18/1!important}.dish .txt{padding:9px 10px 4px!important}.dish .name{font-size:clamp(14px,3.8vw,19px)!important;color:#fff8ed!important}.dish .price{font-size:clamp(15px,4vw,20px)!important;color:#ffad19!important}.dish .dsc{padding:0 10px 10px!important;color:#bdb4a7!important;font-size:13px!important}.add{background:#ffa500!important;color:#17110a!important;border:0!important;border-radius:10px!important;font-weight:800!important}
.card-big,.drawer{background:#151617!important;border-color:#ffa500!important}.card-big .bigprice,.drawer h3,.drawer .total{color:#ffbd45!important}.card-big .addbig,.drawer .send{background:linear-gradient(135deg,#ffb51b,#ff8500)!important;color:#17110a!important;border-radius:11px!important;font-weight:800!important}
.appnav{background:rgba(14,15,16,.97)!important;border-top:1px solid rgba(255,165,0,.4)!important;box-shadow:0 -8px 28px rgba(0,0,0,.58)!important;backdrop-filter:blur(18px)!important;padding:8px 6px calc(8px + env(safe-area-inset-bottom,0px))!important}.appnav button{color:#aaa196!important;font-size:12px!important}.appnav button.on{color:#ffad19!important}.appnav button .ic svg{stroke:currentColor!important;width:23px!important;height:23px!important}
.cartbtn{background:linear-gradient(135deg,#ffb51b,#ff8500)!important;color:#17110a!important;border-radius:28px!important}.offerBanner{background:linear-gradient(100deg,#2a1d0c,#171819)!important;color:#ffc04d!important;border:1px solid rgba(255,165,0,.5)!important;border-radius:15px!important}.thanks{color:#ffad19!important}
@media(min-width:700px){.view{max-width:760px!important}#mainBlocks .cats{grid-template-columns:repeat(3,minmax(0,1fr))!important}.items,.results{grid-template-columns:repeat(3,minmax(0,1fr))!important}}
@media(max-width:380px){.view{padding-left:11px!important;padding-right:11px!important}.dc-quick-actions button{min-height:60px!important;font-size:14px!important}}

</style>
</head>
<body class="<?= (isset($_GET['tv']) && $_GET['tv']==='1') ? 'tv' : '' ?>">
<nav class="appnav" id="appnav">
  <button data-go="home" class="on"><span class="ic"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 11l9-8 9 8"/><path d="M5 10v10h14V10"/></svg></span>الرئيسية</button>
  <button data-go="cats"><span class="ic"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg></span>الأقسام</button>
  <button data-go="pick"><span class="ic"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/></svg></span>اختار لي</button>
  <button data-go="cart"><span class="ic"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="9" cy="20" r="1.5"/><circle cx="18" cy="20" r="1.5"/><path d="M2 3h3l2.6 11.2a1 1 0 0 0 1 .8h9.7a1 1 0 0 0 1-.8L21 7H6"/></svg></span>السلة<span id="navCart"></span></button>
  <button data-go="track"><span class="ic"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 7l9-4 9 4v10l-9 4-9-4z"/><path d="M3 7l9 4 9-4M12 11v10"/></svg></span>طلباتي</button>
</nav>
<div id="splash"><div class="sl"><img src="logo.png" alt="شعار دريم سيتي"></div><div class="nm"><?= $e($S['restaurant_name']) ?></div></div>
<div class="glow"></div>
<?php if ($S['show_clock']): ?><!-- الساعة تظهر تحت العنوان --><?php endif; ?>
<?php if ($S['show_cart']): ?>
<button class="cartbtn" id="cartBtn">🛒 السلة <span class="n" id="cartN">0</span></button>
<?php endif; ?>
<button class="msgbtn" id="msgBtn">💬 راسل الكاشير</button>
<button class="trackbtn" id="trackBtn">📦 متابعة طلبي</button>
<button class="mood" id="moodBtn">🎨 الأجواء</button>
<?php if ($S['show_fab']): ?><button class="fab" id="fab">اختار لي</button><?php endif; ?>

<section class="view on" id="home">
  <div class="topicons">
  <div class="bell"><svg viewBox="0 0 24 24" width="100%" height="100%" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 8-3 8h18s-3-1-3-8"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg><span class="dot" id="bellDot" style="display:none"></span></div>
  <div class="burger"><i></i><i></i><i></i></div>
</div>

  <div class="hero">
    <div class="logo-stage"><div class="frame"><img src="logo.png" alt="شعار"></div></div>
    <h1><?= $e($S['restaurant_name']) ?></h1>
    <div class="rule"></div>
    
    <?php if ($S['show_clock']): ?><div class="clock"><b id="clockT"></b> &nbsp; <span id="clockD"></span></div><?php endif; ?>
    <div class="offers">
      <?php if ($S['show_time_offers']): foreach ($activeTime as $o): ?>
        <div class="offer time"><b><?= $e($o['title']) ?></b><span><?= $e($o['text']) ?></span></div>
      <?php endforeach; endif; ?>
      <?php if ($S['show_offers']): foreach ($S['offers'] as $o): ?>
        <div class="offer"><b><?= $e($o['title']) ?></b><span><?= $e($o['text']) ?></span></div>
      <?php endforeach; endif; ?>
    </div>
  </div>

  <?php if ($S['show_features']): ?>
  <div class="features">
    <?php foreach ($S['features'] as $f): ?>
      <div class="feat"><div class="ic">✦</div><h3><?= $e($f['title']) ?></h3><p><?= $e($f['text']) ?></p></div>
    <?php endforeach; ?>
  </div>
  <?php endif; ?>

  <div class="dc-hero-slider" aria-label="عروض وأطباق دريم سيتي">
    <div class="dc-slide active">
      <img src="images/hero-burger-juice.png" alt="برجر وبطاطس وعصير">
      <div class="dc-slide-copy"><strong>مرحبا بكم في مطاعم دريم سيتي</strong><span>طعم أصيل ... بجودة عالية</span></div>
    </div>
    <div class="dc-slide">
      <img src="images/cats/pizza.jpg" alt="بيتزا طازجة">
      <div class="dc-slide-copy"><strong>بيتزا طازجة</strong><span>اختار وجبتك المفضلة</span></div>
    </div>
    <div class="dc-slide">
      <img src="images/cats/juice.jpg" alt="عصائر طازجة">
      <div class="dc-slide-copy"><strong>عصائر منعشة</strong><span>نكهة تفرح يومك</span></div>
    </div>
    <div class="dc-slide-dots"><i class="active"></i><i></i><i></i></div>
  </div>


  <?php if ($S['show_search']): ?>
  <div class="search">
    <input id="q" type="search" placeholder="ابحث عن وجبة...">
    <div class="chips" id="chips"></div>
  </div>
  <?php endif; ?>

  <div class="dc-quick-actions" aria-label="اختصارات المنيو">
    <button type="button" onclick="document.getElementById('featRow')?.scrollIntoView({behavior:'smooth',block:'center'})"><span>🔥</span> الأكثر طلباً</button>
    <button type="button" onclick="document.getElementById('catGrid')?.scrollIntoView({behavior:'smooth',block:'center'})"><span>👑</span> أقسام المنيو</button>
    <button type="button" onclick="document.querySelector('.offerBanner')?.scrollIntoView({behavior:'smooth',block:'center'})"><span>🏷️</span> عروض خاصة</button>
    <button type="button" onclick="document.getElementById('q')?.focus()"><span>⌕</span> ابحث عن وجبتك</button>
  </div>

  <div id="mainBlocks">
    <?php if ($S['show_featured']): ?><div class="sep">الأكثر طلباً</div><div class="row-scroll" id="featRow"></div><?php endif; ?>
    <div class="menuWrap"><span class="menuPill">منيو المطعم</span></div>
    <div class="cats" id="catGrid"></div>
     <button class="offerBanner" type="button" onclick="window.scrollTo({top:0,behavior:'smooth'})"><span>★</span><span>عروض وخصومات</span><span class="gift">🎁</span></button>
    <?php if ($S['show_ticker']): ?><div class="sep">من أطباقنا</div><div class="ticker"><div class="track" id="track"></div></div><?php endif; ?>
  </div>
  <div id="resultsBox" style="display:none"><div class="sep">النتائج</div><div class="results" id="results"></div></div>
  <div class="thanks">شكراً لزيارتكم</div>
</section>

<section class="view" id="catView">
  <div class="topbar"><button class="back" id="backBtn">← الأقسام</button><h2 id="catTitle"></h2></div>
  <div class="items" id="itemGrid"></div>
  <div class="thanks">شكراً لزيارتكم</div>
</section>

<div class="modal" id="modal">
  <div class="card-big">
    <div class="big" id="mBig"></div>
    <div class="info">
      <div class="cat-name" id="mCat"></div>
      <h2 id="mName"></h2>
      <div class="bigprice" id="mPrice"></div>
      <div class="desc" id="mDesc"></div>
      <div class="pairs" id="mPairs"></div>
      <div class="btns">
        <?php if ($S['show_cart']): ?><button class="addbig" id="mAdd">أضف للسلة</button><?php endif; ?>
        <button class="close" id="mClose">إغلاق</button>
      </div>
    </div>
  </div>
</div>

<?php if ($S['show_cart']): ?>
<div class="drawer" id="drawer">
  <button class="close2" id="dClose">✕</button>
  <h3>سلتك</h3>
  <div class="lines" id="lines"></div>
  <div class="total"><span>المجموع</span><span id="dTotal">0 YR</span></div>
  <?php $dOnly = !empty($S['delivery_only']); ?>
  <?php if (!$dOnly && !empty($S['show_delivery'])): ?>
  <div class="modes"><button class="mode on" data-mode="table">داخل المطعم</button><button class="mode" data-mode="delivery">توصيل للبيت</button></div>
  <?php endif; ?>
  <?php if (!$dOnly): ?><div id="tableBox"><input id="table" type="text" inputmode="numeric" placeholder="رقم الطاولة"></div><?php endif; ?>
  <div id="deliveryBox" style="display:<?= $dOnly ? 'block' : 'none' ?>">
    <button class="loc-btn" type="button" id="getLocationBtn">📍 تحديد موقعي الحالي</button>
    <div id="locationStatus" aria-live="polite">اضغط لتحديد موقعك حتى يصل السائق إليك بدقة</div>
    <input id="dLat" type="hidden"><input id="dLng" type="hidden"><input id="dAccuracy" type="hidden">
    <select id="dDriver" style="width:100%;margin-bottom:1.2vmin;background:transparent;border:0;border-bottom:1px solid var(--gold);color:var(--champagne);font-family:var(--serif);font-size:3.2vmin;padding:1vh 1vmin"></select>
    <input id="dName" type="text" placeholder="الاسم"><input id="dPhone" type="tel" inputmode="tel" placeholder="رقم الجوال"><input id="dAddr" type="text" placeholder="العنوان بالتفصيل">
  </div>
  <button class="send" id="sendBtn">أرسل الطلب</button>
  <button class="wa sms" id="trackBtn">متابعة طلبي والرد على المحاسب</button>
  <?php if (!empty($S['whatsapp'])): ?>
  <button class="wa" id="waBtn">أرسل عبر واتساب</button>
  <button class="wa sms" id="smsBtn">أرسل رسالة نصية (SMS)</button>
  <?php endif; ?>
  <div class="msg" id="sendMsg"></div>
</div>
<?php endif; ?>
<div class="toast" id="toast"></div>
<div class="msgbox" id="trackbox"><div class="msgpanel">
  <button class="x" id="trackX">✕</button>
  <h3>متابعة طلبي</h3>
  <form method="get" action="track.php" target="_blank" style="display:flex;gap:6px;margin-bottom:2vmin"><input name="phone" type="tel" inputmode="tel" placeholder="رقم جوالك (لو الطلب من جهاز ثاني)" style="flex:1;background:transparent;border:0;border-bottom:1px solid var(--gold);color:var(--champagne);font-family:var(--serif);font-size:3vmin"><button type="submit" style="background:var(--gold);color:var(--ink);border:0;padding:0 3vmin;font-family:var(--serif);font-size:3vmin">بحث</button></form>
  <div class="thread" id="trackList"></div>
</div></div>
<div class="trackbox" id="trackbox"><div class="trackpanel">
  <button class="x" id="trackX">✕</button>
  <h3>متابعة طلبي</h3>
  <div class="stt" id="tStatus">—</div>
  <div class="drv" id="tDriver"></div>
  <div class="th" id="tThread"></div>
  <div class="rp"><input id="tReply" placeholder="اكتب رسالة للكاشير"><button id="tSend">أرسل</button></div>
  <div class="msg" id="tMsg"></div>
</div></div>
<div class="msgbox" id="msgbox"><div class="msgpanel">
  <button class="x" id="msgX">✕</button>
  <h3>راسل الكاشير</h3>
  <input id="mTable" type="text" inputmode="numeric" placeholder="رقم الطاولة">
  <textarea id="mText" placeholder="اكتب رسالتك، مثلاً: ممكن ماء إضافي؟"></textarea>
  <button class="go" id="mSend">أرسل</button>
  <div class="msg" id="mMsg"></div>
  <div class="thread" id="mThread"></div>
</div></div>

<?php if ($S['show_fab']): ?>
<div class="picker" id="picker">
  <button id="pkClose" style="position:absolute;top:1.5vmin;left:1.5vmin;background:none;border:0;color:var(--champagne);font-size:4vmin;cursor:pointer">✕</button>
  <h4>الكاشير الذكي</h4>
  <div class="opts" id="opts"></div>
  <div class="res" id="pres"></div>
</div>
<?php endif; ?>

<?php if ($S['show_bubble']): ?>
<div class="bubble" id="bubble"><span id="chatText"></span><span class="cursor"></span></div>
<?php endif; ?>

<script>
  const CATS = <?= json_encode($cats, JSON_UNESCAPED_UNICODE) ?>;
  const CAT_IMG = {"مشروبات": "images/cats/juice.jpg", "بيتزا وبرجر وسندوتشات": "images/cats/pizza.jpg", "سلطات": "images/cats/salad.jpg", "لحوم ودجاج ومشويات": "images/cats/grill.jpg", "شاورما وبروست": "images/cats/broast.jpg", "أرز": "images/cats/rice.jpg", "أطباق عربية وشوربات": "images/cats/stew.jpg", "مقبلات": "images/cats/fries.jpg"};
  const CAT_ICON = {'مشروبات':'🥤','سلطات':'🥗','مقبلات':'🫓','فتة ومخبوزات':'🥖','أطباق عربية وشوربات':'🍲','أرز':'🍚','لحوم ودجاج ومشويات':'🍗','شاورما وبروست':'🌯','بحريات':'🦐','فطور وفول':'🍳','بيتزا وبرجر وسندوتشات':'🍕','حلويات ومثلجات':'🍰','كومبوهات':'🍱','أخرى':'🍽️'};
  const SETTINGS = <?= json_encode(['default_theme' => $S['default_theme'], 'show_cart' => (bool)$S['show_cart']], JSON_UNESCAPED_UNICODE) ?>;
  const ALL = CATS.flatMap(c => c.items.map(x => ({...x, cat: c.name})));
  const TAGICON = {'حار':'🌶️','نباتي':'🥬','مميز':'⭐','أطفال':'🧸','عائلة':'👨‍👩‍👧'};
  const TAGS = Object.keys(TAGICON);
  const esc = s => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const fmt = n => Number(n).toLocaleString('en-US');
  const pick = a => a[Math.floor(Math.random() * a.length)];
  const shuffle = a => [...a].sort(() => Math.random() - .5);
  const bgOf = img => img ? `background-image:url('${esc(img)}')` : '';
  const tagsOf = it => Array.isArray(it.tags) ? it.tags : [];
  const idxOf = it => ALL.findIndex(x => x.name === it.name && x.price === it.price && x.cat === it.cat);
  const $ = id => document.getElementById(id);
  const has = (cat, arr) => arr.includes(cat);

  // ===== أنواع الوجبات والمشروبات المناسبة (منطق الاقتراح) =====
  const MEAT = ['لحوم ودجاج ومشويات','شاورما وبروست','بحريات','أطباق عربية وشوربات'];
  const PIZZA = ['بيتزا وبرجر وسندوتشات'];
  const RICE = ['أرز'];
  const SWEET = ['حلويات ومثلجات'];
  const SALAD = ['سلطات','مقبلات'];
  const MAINS = ALL.filter(x => has(x.cat, [...MEAT, ...PIZZA, ...RICE, 'فطور وفول']));
  const DRINKS = ALL.filter(x => x.cat === 'مشروبات');
  const PREF = {
    meat: ['عصير','ماء','كوكا','شاي'],
    pizza: ['كوكا','عصير','ماء'],
    rice: ['عصير','ماء','شاي'],
    sweet: ['قهوة','شاي','عصير'],
    salad: ['عصير','ماء'],
  };
  function kindOf(it) {
    if (has(it.cat, SWEET)) return 'sweet';
    if (has(it.cat, PIZZA)) return 'pizza';
    if (has(it.cat, RICE)) return 'rice';
    if (has(it.cat, SALAD)) return 'salad';
    return 'meat';
  }
  // مشروب مناسب لوجبة معيّنة (ما يطلع قهوة مع بيتزا مثلاً)
  function drinkFor(it) {
    const prefs = PREF[kindOf(it)];
    const good = DRINKS.filter(d => prefs.some(p => d.name.includes(p)));
    return good.length ? pick(good) : (DRINKS.length ? pick(DRINKS) : null);
  }
  const pairText = it => {
    const d = drinkFor(it);
    return d ? `يتنسّق مع: ${d.name}` : '';
  };
  // وجبة مقترحة كاملة ومعقولة حسب المزاج
  function buildCombo(mood) {
    const main = mood === 'خفيف' ? pick(ALL.filter(x => has(x.cat, SALAD)) .length ? ALL.filter(x => has(x.cat, SALAD)) : ALL)
      : mood === 'حلو' ? pick(ALL.filter(x => has(x.cat, SWEET)))
      : mood === 'للأطفال' ? pick(ALL.filter(x => has(x.cat, PIZZA)).concat(ALL.filter(x => x.cat === 'شاورما وبروست')))
      : pick(MAINS);
    if (!main) return [];
    const list = [main];
    if (mood === 'للعائلة') {
      const rice = ALL.filter(x => has(x.cat, RICE)); const sal = ALL.filter(x => has(x.cat, SALAD));
      if (rice.length) list.push(pick(rice)); if (sal.length) list.push(pick(sal));
    }
    if (mood !== 'خفيف') { const d = drinkFor(main); if (d) list.push(d); }
    return list.filter(Boolean);
  }

  // ===== السلة =====
  let cart = {};
  try { cart = JSON.parse(localStorage.getItem('dreamCart') || '{}'); } catch (e) { cart = {}; }
  const saveCart = () => { try { localStorage.setItem('dreamCart', JSON.stringify(cart)); } catch (e) {} };
  const cartCount = () => Object.values(cart).reduce((a, b) => a + b, 0);
  const cartTotal = () => Object.entries(cart).reduce((a, [i, q]) => a + q * ALL[i].price, 0);
  function toast(t) { const el = $('toast'); el.textContent = t; el.classList.add('on'); clearTimeout(toast.t); toast.t = setTimeout(() => el.classList.remove('on'), 1400); }
  function addToCart(i) { cart[i] = (cart[i] || 0) + 1; saveCart(); updateCart(); toast('تمت الإضافة: ' + ALL[i].name); }
  function updateCart() {
    if ($('cartN')) $('cartN').textContent = cartCount();
    if (!$('lines')) return;
    $('dTotal').textContent = fmt(cartTotal()) + ' YR';
    const keys = Object.keys(cart).filter(k => cart[k] > 0);
    $('lines').innerHTML = keys.length ? keys.map(k => {
      const it = ALL[k];
      return `<div class="line-it"><div class="q"><span>${esc(it.name)}</span><span><button data-d="${k}">−</button> ${cart[k]} <button data-u="${k}">+</button></span></div><span class="sub">${fmt(it.price * cart[k])} YR</span><span></span></div>`;
    }).join('') : '<p style="color:var(--muted)">السلة فاضية، اختر وجبة وأضفها.</p>';
  }
  if ($('lines')) {
    $('lines').addEventListener('click', e => {
      const d = e.target.dataset;
      if (d.u !== undefined) cart[d.u] = (cart[d.u] || 0) + 1;
      if (d.d !== undefined) { cart[d.d] = (cart[d.d] || 0) - 1; if (cart[d.d] <= 0) delete cart[d.d]; }
      saveCart(); updateCart();
    });
    if ($('cartBtn')) $('cartBtn').addEventListener('click', () => { updateCart(); $('drawer').classList.add('open'); });
    if ($('dClose')) $('dClose').addEventListener('click', () => $('drawer').classList.remove('open'));
    $('sendBtn').addEventListener('click', async () => {
      const msg = $('sendMsg');
      const p = orderPayload();
      if (!p.items.length) { msg.textContent = 'السلة فاضية'; return; }
      if (p.err) { msg.textContent = p.err; return; }
      msg.textContent = 'جاري الإرسال...';
      try {
        const body = p.type === 'delivery' ? { type: 'delivery', driver: p.driver, lat: p.lat, lng: p.lng, accuracy: p.accuracy, name: p.name, phone: p.phone, address: p.address, items: p.items } : { table: p.table, items: p.items };
        const r = await fetch('order.php', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
        const j = await r.json();
        if (j.ok) { if (p.type === 'delivery' && j.id) { try { localStorage.setItem('dreamLastOrder', j.id); } catch (e) {} } cart = {}; saveCart(); updateCart(); msg.textContent = j.merged ? 'تمت إضافة طلبك على طاولتك ✔' : 'تم إرسال طلبك ✔ بالعافية'; }
        else msg.textContent = j.msg || 'تعذر الإرسال';
      } catch (e) { msg.textContent = 'تعذر الاتصال بالشبكة، جرّب مرة ثانية'; }
    });
  }

  // ===== الساعة =====
  function tickClock() {
    const d = new Date();
    if ($('clockT')) $('clockT').textContent = d.toLocaleTimeString('ar', { hour: '2-digit', minute: '2-digit' });
    if ($('clockD')) $('clockD').textContent = d.toLocaleDateString('ar', { weekday: 'long', day: 'numeric', month: 'long' });
  }
  tickClock(); setInterval(tickClock, 1000);

  // ===== الشريط والأقسام والأكثر طلباً =====
  if ($('track')) {
    const withImg = ALL.filter(x => x.img);
    const strip = (withImg.length ? withImg : ALL).slice(0, 24);
    const h = strip.map(it => `<div class="tick" data-idx="${idxOf(it)}" style="${bgOf(it.img)}"><span class="tn">${esc(it.name)}</span></div>`).join('');
    $('track').innerHTML = h + h;
  }
  function dishCard(it) {
    const i = idxOf(it);
    const t = tagsOf(it).filter(x => TAGICON[x]).map(x => `<span>${TAGICON[x]} ${esc(x)}</span>`).join('');
    return `<div class="dish" data-idx="${i}"><div class="pic" style="${bgOf(it.img)}">${t ? `<div class="tags">${t}</div>` : ''}</div>
      <div class="txt"><span class="name">${esc(it.name)}</span><span class="price">${fmt(it.price)} <small>YR</small></span></div>
      ${it.desc ? `<div class="dsc">${esc(it.desc)}</div>` : ''}
      ${SETTINGS.show_cart ? `<button class="add" data-add="${i}">أضف للسلة ＋</button>` : ''}</div>`;
  }
  if ($('featRow')) {
    const f = ALL.filter(x => tagsOf(x).includes('مميز')).slice(0, 10);
    $('featRow').innerHTML = (f.length ? f : ALL.filter(x => x.img).slice(0, 8)).map(dishCard).join('');
  }
  CATS.forEach((c, i) => {
    const first = c.items.find(x => x.img);
    const ovr = CAT_IMG[c.name];
    const bg = ovr ? `background-image:url('${esc(ovr)}')` : first ? `background-image:url('${esc(first.img)}')` : 'background:linear-gradient(135deg,#5C1F2A,#241913)';
    const el = document.createElement('div');
    el.className = 'cat';
    el.style.animationDelay = (0.6 + i * 0.07) + 's';
    if (/برجر/.test(c.name)) el.classList.add('steam');
    el.innerHTML = `<div class="bg" style="${bg}"></div><div class="shade"></div><span class="count">${c.items.length}</span><div class="label"><h3>${CAT_ICON[c.name] || '🍽️'} ${esc(c.name)}</h3><small>اضغط للدخول</small></div>`;
    const bgEl = el.querySelector('.bg'); if (bgEl) bgEl.style.animationDelay = el.style.animationDelay;
    el.addEventListener('click', () => openCat(i));
    $('catGrid').appendChild(el);
  });
  function openCat(i) {
    $('catTitle').textContent = CATS[i].name;
    $('itemGrid').innerHTML = CATS[i].items.map(dishCard).join('');
    $('home').classList.remove('on'); $('catView').classList.add('on');
    window.scrollTo({ top: 0 });
    history.pushState({ cat: i }, '', '#cat-' + i);
    observeDishes($('itemGrid'));
  }
  function goHome() {
    $('catView').classList.remove('on'); $('home').classList.add('on');
    window.scrollTo({ top: 0 });
    history.pushState({}, '', location.pathname);
  }
  $('backBtn').addEventListener('click', goHome);
  window.addEventListener('popstate', e => { if (e.state && e.state.cat !== undefined) openCat(e.state.cat); else goHome(); });
  function observeDishes(root) {
    const io = new IntersectionObserver(es => es.forEach(e => { if (e.isIntersecting) { e.target.classList.add('show'); io.unobserve(e.target); } }), { threshold: 0.1 });
    root.querySelectorAll('.dish').forEach(d => io.observe(d));
  }
  observeDishes(document);

  // ===== البحث والفلترة =====
  if ($('chips')) {
    let activeChip = 'all';
    ['all', ...TAGS].forEach(t => {
      const b = document.createElement('button');
      b.className = 'chip' + (t === 'all' ? ' on' : '');
      b.textContent = t === 'all' ? 'الكل' : (TAGICON[t] + ' ' + t);
      b.addEventListener('click', () => { activeChip = t; $('chips').querySelectorAll('.chip').forEach(x => x.classList.toggle('on', x === b)); apply(); });
      $('chips').appendChild(b);
    });
    const apply = () => {
      const q = $('q').value.trim();
      const on = q !== '' || activeChip !== 'all';
      $('mainBlocks').style.display = on ? 'none' : '';
      $('resultsBox').style.display = on ? '' : 'none';
      if (!on) return;
      const list = ALL.filter(it => (q === '' || it.name.includes(q) || it.cat.includes(q) || (it.desc || '').includes(q)) && (activeChip === 'all' || tagsOf(it).includes(activeChip)));
      $('results').innerHTML = list.length ? list.map(dishCard).join('') : '<div class="empty">ما لقينا وجبة بهالمواصفات</div>';
      observeDishes($('results'));
    };
    $('q').addEventListener('input', apply);
  }

  // ===== تكبير الوجبة =====
  function showDish(i) {
    const it = ALL[i]; if (!it) return;
    $('mBig').style.cssText = it.img ? bgOf(it.img) : 'background:linear-gradient(135deg,#5C1F2A,#241913)';
    $('mCat').textContent = it.cat;
    $('mName').textContent = it.name;
    $('mPrice').innerHTML = fmt(it.price) + ' <small>YR</small>';
    $('mDesc').textContent = it.desc || '';
    $('mPairs').textContent = pairText(it);
    if ($('mAdd')) $('mAdd').dataset.add = i;
    $('modal').classList.add('open');
  }
  if ($('mClose')) $('mClose').addEventListener('click', () => $('modal').classList.remove('open'));
  if ($('modal')) $('modal').addEventListener('click', e => { if (e.target.id === 'modal') $('modal').classList.remove('open'); });
  if ($('mAdd')) $('mAdd').addEventListener('click', e => { addToCart(+e.currentTarget.dataset.add); $('modal').classList.remove('open'); });
  document.addEventListener('click', e => {
    const add = e.target.closest('[data-add]');
    if (add) { e.stopPropagation(); addToCart(+add.dataset.add); return; }
    const card = e.target.closest('.dish, .tick');
    if (card && card.dataset.idx !== undefined && card.dataset.idx !== '-1') showDish(+card.dataset.idx);
  });

  // ===== اختار لي: وجبة معقولة كاملة =====
  if ($('fab')) {
    const MOODS = ['خفيف','شبعان','حلو','للعائلة','للأطفال'];
    if ($('fab')) $('fab').addEventListener('click', () => $('picker').classList.toggle('open'));
    MOODS.forEach(m => {
      const b = document.createElement('button');
      b.className = 'opt'; b.textContent = m;
      b.addEventListener('click', () => {
        $('opts').querySelectorAll('.opt').forEach(x => x.classList.remove('on')); b.classList.add('on');
        renderCombo(m);
      });
      $('opts').appendChild(b);
    });
    function renderCombo(m) {
      const combo = buildCombo(m);
      if (!combo.length) { $('pres').innerHTML = '<div class="combo">ما عندنا اقتراح لهذا المزاج الحين</div>'; return; }
      const sum = combo.reduce((a, x) => a + x.price, 0);
      const ids = combo.map(x => idxOf(x));
      $('pres').innerHTML = `<div class="combo">
        <div style="color:var(--sage);margin-bottom:.8vmin">وجبة مقترحة لمزاج "${esc(m)}"</div>
        ${combo.map((x, k) => `<div class="it" data-idx="${ids[k]}"><span>${esc(x.name)}</span><span style="direction:ltr">${fmt(x.price)} YR</span></div>`).join('')}
        <div class="sum">المجموع: ${fmt(sum)} YR</div>
        ${SETTINGS.show_cart ? `<button class="addc" data-combo="${ids.join(',')}">أضف الكل للسلة</button>` : ''}
      </div>`;
    }
    $('pres').addEventListener('click', e => {
      const c = e.target.closest('[data-combo]');
      if (c) { c.dataset.combo.split(',').forEach(i => { cart[+i] = (cart[+i] || 0) + 1; }); saveCart(); updateCart(); toast('تمت إضافة الوجبة للسلة'); return; }
      const c2 = e.target.closest('[data-combo2]');
      if (c2) { c2.dataset.combo2.split(',').forEach(pair => { const [i, q] = pair.split(':').map(Number); cart[i] = (cart[i] || 0) + q; }); saveCart(); updateCart(); toast('تمت إضافة الاقتراح للسلة'); return; }
      const d = e.target.closest('[data-idx]'); if (d) showDish(+d.dataset.idx);
    });
  }

  // ===== المنيو يتحدث: اقتراحات معقولة =====
  if ($('chatText')) {
    const LINES = [
      () => `عندنا ${ALL.length} وجبة في ${CATS.length} أقسام`,
      () => { const m = pick(MAINS); const d = drinkFor(m); return d ? `جرّب ${m.name} مع ${d.name}` : `جرّب ${m.name}`; },
      () => { const s = pick(ALL.filter(x => has(x.cat, SWEET))); return s ? `حابب تختم بحلى؟ جرّب ${s.name} مع قهوة` : 'عندنا حلى يومي'; },
      () => { const s = pick(ALL.filter(x => has(x.cat, SALAD))); return s ? `خفيف؟ جرّب ${s.name}` : 'خفيف؟ اختر من السلطات'; },
      () => { const m = pick(ALL.filter(x => has(x.cat, PIZZA))); return m ? `للعائلة؟ بيتزا ${m.name} تكفي الجميع` : 'للعائلة؟ اختر وجبة كبيرة'; },
      () => 'اضغط على أي وجبة وتشوفها بالتفصيل، وأضفها للسلة',
      () => 'تحتار؟ اضغط "اختار لي" وأقترح عليك وجبة كاملة',
    ];
    let typing = true, ci = 0, cur = '';
    function typeLoop() {
      if (typing) {
        if (!cur) cur = pick(LINES)();
        ci++; $('chatText').textContent = cur.slice(0, ci);
        if (ci >= cur.length) { typing = false; setTimeout(typeLoop, 3200); return; }
        setTimeout(typeLoop, 40);
      } else { ci = 0; typing = true; cur = ''; $('chatText').textContent = ''; setTimeout(typeLoop, 500); }
    }
    typeLoop();
  }

  // ===== الأجواء =====
  const THEMES = ['theme-night','theme-day','theme-party'];
  const NAMES = {'theme-night':'ليلي','theme-day':'نهاري','theme-party':'احتفالي'};
  function applyTheme(t) { document.body.classList.remove(...THEMES); document.body.classList.add(t); $('moodBtn').textContent = '🎨 ' + NAMES[t]; try { localStorage.setItem('menuTheme', t); } catch (e) {} }
  let saved = null; try { saved = localStorage.getItem('menuTheme'); } catch (e) {}
  const hr = new Date().getHours();
  const auto = hr >= 6 && hr < 17 ? 'theme-day' : 'theme-night';
  applyTheme(saved && THEMES.includes(saved) ? saved : (SETTINGS.default_theme !== 'auto' ? SETTINGS.default_theme : auto));
  $('moodBtn').addEventListener('click', () => {
    const cur = THEMES.find(t => document.body.classList.contains(t));
    applyTheme(THEMES[(THEMES.indexOf(cur) + 1) % THEMES.length]);
  });
  // وضع التلفزيون: يتنقل بين الرئيسية والأقسام تلقائياً
  if (document.body.classList.contains('tv') && window.innerWidth >= 900) { document.body.classList.add('tv-on');
    let step = -1;
    const SLIDE = 9000;
    setInterval(() => {
      step = (step + 1) % (CATS.length + 1);
      if (step === 0) goHome(); else openCat(step - 1);
    }, SLIDE);
  }
  // ===== رسائل الزبون للكاشير =====
  if ($('msgBtn')) {
    const box = $('msgbox');
    const tableInput = $('mTable');
    try { tableInput.value = localStorage.getItem('dreamTable') || ''; } catch (e) {}
    const esc2 = x => esc(x);
    async function loadThread() {
      const t = tableInput.value.trim();
      if (!t) { $('mThread').innerHTML = ''; return; }
      try {
        const r = await fetch('chat.php?action=list&table=' + encodeURIComponent(t));
        const j = await r.json();
        $('mThread').innerHTML = j.messages.map(m => `<div class="me">💬 ${esc2(m.text)} <span style="color:var(--mist);font-size:2.4vmin">· ${esc2(m.time)}</span></div>` + (m.reply ? `<div class="rep">↩ الكاشير: ${esc2(m.reply)}</div>` : `<div class="rep" style="color:var(--mist)">بانتظار الرد...</div>`)).join('');
      } catch (e) {}
    }
    if ($('msgBtn')) $('msgBtn').addEventListener('click', () => { box.classList.add('open'); loadThread(); });
    if ($('msgX')) $('msgX').addEventListener('click', () => box.classList.remove('open'));
    box.addEventListener('click', e => { if (e.target === box) box.classList.remove('open'); });
    tableInput.addEventListener('change', () => { try { localStorage.setItem('dreamTable', tableInput.value.trim()); } catch (e) {} loadThread(); });
    $('mSend').addEventListener('click', async () => {
      const table = tableInput.value.trim(), text = $('mText').value.trim();
      if (!table || !text) { $('mMsg').textContent = 'اكتب رقم الطاولة والرسالة'; return; }
      try { localStorage.setItem('dreamTable', table); } catch (e) {}
      $('mMsg').textContent = 'جاري الإرسال...';
      try {
        const r = await fetch('chat.php?action=send', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ table, text }) });
        const j = await r.json();
        if (j.ok) { $('mText').value = ''; $('mMsg').textContent = 'تم الإرسال ✔ الكاشير بيرد عليك'; loadThread(); }
        else $('mMsg').textContent = j.msg || 'تعذر الإرسال';
      } catch (e) { $('mMsg').textContent = 'تعذر الاتصال بالشبكة'; }
    });
    setInterval(() => { if (box.classList.contains('open')) loadThread(); }, 8000);
  }

  // ===== وضع الطلب: طاولة أو توصيل + واتساب =====
  const DELIVERY_ONLY = <?= $dOnly ? 'true' : 'false' ?>;
  const WA_NUMBER = <?= json_encode(preg_replace('/[^0-9]/', '', (string)($S['whatsapp'] ?? ''))) ?>;
  let mode = <?= $dOnly ? "'delivery'" : "'table'" ?>;
  document.querySelectorAll('.mode').forEach(b => b.addEventListener('click', () => {
    mode = b.dataset.mode;
    document.querySelectorAll('.mode').forEach(x => x.classList.toggle('on', x === b));
    $('tableBox').style.display = mode === 'table' ? '' : 'none';
    $('deliveryBox').style.display = mode === 'delivery' ? '' : 'none';
  }));
  function orderPayload() {
    const items = Object.entries(cart).filter(([, q]) => q > 0).map(([i, q]) => ({ name: ALL[i].name, qty: q, price: ALL[i].price }));
    const total = items.reduce((a, x) => a + x.qty * x.price, 0);
    if (mode === 'delivery') return { type: 'delivery', lat: $('dLat') ? $('dLat').value : '', lng: $('dLng') ? $('dLng').value : '', accuracy: $('dAccuracy') ? $('dAccuracy').value : '', driver: $('dDriver') ? $('dDriver').value : '', name: $('dName').value.trim(), phone: $('dPhone').value.trim(), address: $('dAddr').value.trim(), items, total, err: (!$('dName').value.trim() || !$('dPhone').value.trim() || !$('dAddr').value.trim()) ? 'اكتب الاسم والجوال والعنوان' : '' };
    const table = $('table').value.trim();
    return { type: 'table', table, items, total, err: table ? '' : 'اكتب رقم الطاولة أولاً' };
  }
  if ($('waBtn')) $('waBtn').addEventListener('click', () => {
    const p = orderPayload();
    if (!p.items.length) { $('sendMsg').textContent = 'السلة فاضية'; return; }
    if (p.err) { $('sendMsg').textContent = p.err; return; }
    const lines = p.items.map(x => `• ${x.name} × ${x.qty}`).join('\n');
    const head = p.type === 'delivery' ? `طلب توصيل\nالاسم: ${p.name}\nالجوال: ${p.phone}\nالعنوان: ${p.address}` : `طلب طاولة ${p.table}`;
    const text = `${head}\n\n${lines}\n\nالمجموع: ${fmt(p.total)} YR`;
    window.open('https://wa.me/' + WA_NUMBER + '?text=' + encodeURIComponent(text), '_blank');
  });

  // ===== إرسال الطلب كرسالة نصية (SMS) =====
  if ($('smsBtn')) $('smsBtn').addEventListener('click', () => {
    const p = orderPayload();
    if (!p.items.length) { $('sendMsg').textContent = 'السلة فاضية'; return; }
    if (p.err) { $('sendMsg').textContent = p.err; return; }
    const lines = p.items.map(x => `- ${x.name} x${x.qty}`).join('\n');
    const head = p.type === 'delivery' ? `طلب توصيل\nالاسم: ${p.name}\nالجوال: ${p.phone}\nالعنوان: ${p.address}` : `طلب طاولة ${p.table}`;
    const body = `${head}\n${lines}\nالمجموع: ${fmt(p.total)} YR`;
    window.location.href = 'sms:+' + WA_NUMBER + '?body=' + encodeURIComponent(body);
  });

  // ===== متابعة الطلب =====
  if ($('trackBtn')) {
    const TB = $('trackbox');
    const getId = () => { try { return localStorage.getItem('dreamLastOrder') || ''; } catch (e) { return ''; } };
    const SL = {new:'جاري التجهيز', ready:'جاهز للتوصيل', out:'السائق في الطريق', closed:'تم التوصيل'};
    async function loadTrack() {
      const id = getId();
      if (!id) { $('tStatus').textContent = 'ما عندك طلب توصيل مسجل بعد'; $('tThread').innerHTML = ''; return; }
      try {
        const r = await fetch('order.php?status=' + encodeURIComponent(id));
        const j = await r.json();
        if (!j.ok) { $('tStatus').textContent = 'الطلب غير موجود'; return; }
        $('tStatus').textContent = SL[j.status] || j.status;
        $('tDriver').textContent = j.driver ? ('السائق: ' + j.driver) : '';
        $('tThread').innerHTML = j.thread.map(m => `<div class="${m.from === 'customer' ? '' : 'c'}">${m.from === 'customer' ? '👤 أنت' : '🧾 الكاشير'}: ${esc(m.text)} <span style="color:var(--mist)">· ${esc(m.time)}</span></div>`).join('');
      } catch (e) { $('tMsg').textContent = 'تعذر تحديث الحالة'; }
    }
    if ($('trackBtn')) $('trackBtn').addEventListener('click', () => { TB.classList.add('open'); loadTrack(); });
    if ($('trackX')) $('trackX').addEventListener('click', () => TB.classList.remove('open'));
    TB.addEventListener('click', e => { if (e.target === TB) TB.classList.remove('open'); });
    $('tSend').addEventListener('click', async () => {
      const text = $('tReply').value.trim(), id = getId();
      if (!id) { $('tMsg').textContent = 'ما عندك طلب مسجل'; return; }
      if (!text) { $('tMsg').textContent = 'اكتب الرسالة'; return; }
      try {
        const r = await fetch('order.php', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ action: 'msg', id, text }) });
        const j = await r.json();
        if (j.ok) { $('tReply').value = ''; $('tMsg').textContent = 'تم الإرسال ✔'; loadTrack(); }
        else $('tMsg').textContent = j.msg || 'تعذر الإرسال';
      } catch (e) { $('tMsg').textContent = 'تعذر الاتصال'; }
    });
    setInterval(() => { if (TB.classList.contains('open')) loadTrack(); }, 10000);
  }

  // ===== اختيار السائق =====
  (function () {
    const sel = $('dDriver'); if (!sel) return;
    const names = <?= json_encode(array_values(array_map(fn($d) => $d['name'], $S['drivers'] ?? [])), JSON_UNESCAPED_UNICODE) ?>;
    sel.innerHTML = '<option value="">اختر السائق (اختياري)</option>' + names.map(n => `<option value="${esc(n)}">${esc(n)}</option>`).join('');
  })();

  // ===== متابعة الطلب والرد على المحاسب =====
  const myOrders = () => { try { return JSON.parse(localStorage.getItem('dreamOrders') || '[]'); } catch (e) { return []; } };
  const myTokens = () => { try { return JSON.parse(localStorage.getItem('dreamTokens') || '{}'); } catch (e) { return {}; } };
  function saveOrderId(id, token) {
    const a = [id, ...myOrders().filter(x => x !== id)].slice(0, 5);
    try { localStorage.setItem('dreamOrders', JSON.stringify(a)); if (token) { const t = myTokens(); t[id] = token; localStorage.setItem('dreamTokens', JSON.stringify(t)); } } catch (e) {}
  }
  const STAGE = { new: 'تم استلام طلبك', received: 'وصل الطلب للمحاسب', preparing: 'طلبك يتجهز', out: 'الطلب في الطريق إليك', closed: 'تم التسليم' };
  function renderTrack() {
    const ids = myOrders(), tok = myTokens();
    if (!ids.length) { $('trackList').innerHTML = '<p>ما عندك طلبات محفوظة على هذا الجهاز، ابحث برقم جوالك</p>'; return; }
    $('trackList').innerHTML = ids.map(id => tok[id]
      ? `<div class="me">طلب محفوظ على هذا الجهاز</div><a class="trGo" href="track.php?id=${encodeURIComponent(id)}&t=${encodeURIComponent(tok[id])}" target="_blank" style="display:block;background:var(--gold);color:var(--ink);text-align:center;padding:10px;margin:6px 0;font-family:var(--serif);font-size:3.2vmin;text-decoration:none">افتح المتابعة والرسائل</a>`
      : `<div class="me">طلب بدون رمز على هذا الجهاز، ابحث برقم جوالك</div>`).join('');
  }
  $('trackBtn').addEventListener('click', () => { $('trackbox').classList.add('open'); renderTrack(); });
  $('trackX').addEventListener('click', () => $('trackbox').classList.remove('open'));
  if ($('trackList')) $('trackList').addEventListener('click', async e => {
    const b = e.target.closest('.trSend'); if (!b) return;
    const inp = $('trackList').querySelector(`.trIn[data-oid="${b.dataset.oid}"]`);
    const text = inp ? inp.value.trim() : ''; if (!text) return;
    const rr = await fetch('chat.php?action=customer_reply', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ id: b.dataset.oid, text, token: myTokens()[b.dataset.oid] || '' }) });
    if (!rr.ok) { alert('ما قدرنا نرسل الرسالة من هذا الجهاز'); return; }
    renderTrack();
  });
  if ($('trFind')) $('trFind').addEventListener('click', async () => {
    const ph = $('trPhone').value.trim();
    if (!ph) return;
    try {
      const r = await fetch('chat.php?action=find&phone=' + encodeURIComponent(ph), { cache: 'no-store' });
      const j = await r.json();
      if (!j.ok) { $('trackList').innerHTML = '<div class="me">' + esc(j.msg || 'تعذر البحث') + '</div>'; return; }
      if (!j.ids.length) { $('trackList').innerHTML = '<div class="me">ما لقينا طلبات بهالرقم</div>'; return; }
      j.ids.forEach(id => saveOrderId(id, (j.tokens || {})[id]));
      renderTrack();
    } catch (e) { $('trackList').innerHTML = '<div class="me">تعذر الاتصال بالسيرفر</div>'; }
  });
  setInterval(() => { if ($('trackbox').classList.contains('open')) renderTrack(); }, 8000);

  if ($('pkClose')) $('pkClose').addEventListener('click', () => { $('picker').classList.remove('open'); if ($('opts')) $('opts').style.display = ''; });
  // ===== الكاشير الذكي: وجبة متوازنة للعدد والميزانية من المنيو الموجود فقط =====
  function buildMeal(B, N, T) {
    const bad = x => /كيس|رغيف|خبز|صوص|ثوم|شيبس/.test(x.name);
    const mainPools = { meat: ALL.filter(x => has(x.cat, MEAT)), pizza: ALL.filter(x => has(x.cat, PIZZA)), rice: ALL.filter(x => has(x.cat, RICE)), salad: [], any: ALL.filter(x => has(x.cat, [...MEAT, ...PIZZA, ...RICE])) };
    const mainsPool = shuffle((mainPools[T] || mainPools.any).filter(x => x.price >= 300 && !bad(x)));
    const saladPool = shuffle(ALL.filter(x => has(x.cat, SALAD) && x.price >= 150 && !bad(x)));
    const drinkPool = shuffle(DRINKS.filter(x => x.price >= 200 && /عصير|كوكتيل|كوكا|ماء|شاي|قهوة/.test(x.name)));
    const sweetPool = shuffle(ALL.filter(x => has(x.cat, SWEET) && x.price >= 300 && !bad(x)));
    const lines = []; let sum = 0;
    const fits = p => !B || sum + p <= B;
    const add = (it, q) => { lines.push({ it, q }); sum += it.price * q; };
    // الوجبات الرئيسية: واحدة لكل شخصين تقريباً
    const mainsWanted = Math.max(1, Math.ceil(N / 2));
    let mains = 0;
    for (const it of mainsPool) { if (mains >= mainsWanted) break; if (fits(it.price)) { add(it, 1); mains++; } }
    if (!mains) return { lines: [], sum: 0, err: 'ما لقينا وجبة رئيسية بهالميزانية، زوّد الميزانية' };
    // سلطة واحدة لو فيه أكثر من شخص
    if (N >= 3 && saladPool.length) { const sl = saladPool.find(x => fits(x.price)); if (sl) add(sl, 1); }
    // مشروب لكل شخص
    const dr = drinkPool.find(x => fits(x.price * N)) || drinkPool.find(x => fits(x.price));
    if (dr) { const q = fits(dr.price * N) ? N : 1; add(dr, q); }
    // حلى اختياري إذا بقى ميزانية
    if (N >= 3) { const sw = sweetPool.find(x => fits(x.price)); if (sw) add(sw, 1); }
    return { lines, sum, err: '' };
  }
  function smartPanel() {
    $('pres').innerHTML = `<div class="combo">
      <div style="color:var(--sage);margin-bottom:1vmin">الكاشير الذكي</div>
      <input id="smB" type="number" min="0" placeholder="ميزانيتك (YR)" style="width:100%;margin-bottom:1vmin;background:transparent;border:0;border-bottom:1px solid var(--gold);color:var(--champagne);font-family:var(--serif);font-size:3.2vmin;padding:1vh 1vmin">
      <input id="smN" type="number" min="1" placeholder="عدد الأشخاص" style="width:100%;margin-bottom:1vmin;background:transparent;border:0;border-bottom:1px solid var(--gold);color:var(--champagne);font-family:var(--serif);font-size:3.2vmin;padding:1vh 1vmin">
      <select id="smT" style="width:100%;margin-bottom:1vmin;background:transparent;border:0;border-bottom:1px solid var(--gold);color:var(--champagne);font-family:var(--serif);font-size:3.2vmin;padding:1vh 1vmin">
        <option value="any">ما عندي تفضيل</option><option value="meat">لحوم ومشويات</option><option value="pizza">بيتزا وبرجر</option><option value="rice">أرز وأطباق عربية</option>
      </select>
      <button class="addc" id="smGo">اقترح لي</button>
      <div id="smOut" style="margin-top:1.2vmin"></div></div>`;
    $('smGo').addEventListener('click', () => {
      const B = parseFloat($('smB').value) || 0, N = Math.max(1, parseInt($('smN').value, 10) || 2), T = $('smT').value;
      const meal = buildMeal(B, N, T);
      if (meal.err || !meal.lines.length) { $('smOut').innerHTML = `<div>${esc(meal.err || 'ما لقينا اقتراح')}</div>`; return; }
      const ids = meal.lines.map(l => idxOf(l.it) + ':' + l.q).join(',');
      $('smOut').innerHTML = meal.lines.map(l => `<div class="it" data-idx="${idxOf(l.it)}"><span>${esc(l.it.name)}${l.q > 1 ? ' × ' + l.q : ''}</span><span style="direction:ltr">${fmt(l.it.price * l.q)} YR</span></div>`).join('')
        + `<div class="sum">المجموع: ${fmt(meal.sum)} YR${B ? ' · المتبقي من الميزانية: ' + fmt(B - meal.sum) + ' YR' : ''}</div>`
        + (SETTINGS.show_cart ? `<button class="addc" data-combo2="${ids}">أضف الاقتراح للسلة</button>` : '');
    });
  }
  if ($('opts')) {
    const sb = document.createElement('button');
    sb.className = 'opt'; sb.textContent = 'الكاشير الذكي';
    sb.addEventListener('click', () => { $('opts').querySelectorAll('.opt').forEach(x => x.classList.remove('on')); sb.classList.add('on'); smartPanel(); });
    $('opts').appendChild(sb);
  }

  // ===== الشاشة الافتتاحية: تختفي لحالها، وتظهر مرة وحدة في الجلسة =====
  (function () {
    const sp = document.getElementById('splash'); if (!sp) return;
    const closeSplash = () => { sp.classList.add('hide'); setTimeout(() => sp.remove(), 1000); };
    if (sessionStorage.getItem('splashShown')) { sp.remove(); return; }
    sessionStorage.setItem('splashShown', '1');
    setTimeout(closeSplash, 3000);
    sp.addEventListener('click', closeSplash);
  })();

  // ===== تسجيل التطبيق للعمل بدون تحميل من جديد =====
  if ('serviceWorker' in navigator) { navigator.serviceWorker.register('sw.js').catch(() => {}); }
  // ===== شريط التنقل السفلي =====
  document.body.classList.add('hasnav');
  if ($('moodBtn') && document.querySelector('.hero')) document.querySelector('.hero').appendChild($('moodBtn'));
  document.querySelectorAll('#appnav button').forEach(b => b.addEventListener('click', () => {
    document.querySelectorAll('#appnav button').forEach(x => x.classList.toggle('on', x === b));
    const go = b.dataset.go;
    if (go === 'home') { if (typeof goHome === 'function') goHome(); window.scrollTo({ top: 0, behavior: 'smooth' }); }
    if (go === 'cats') { if (!$('home').classList.contains('on')) goHome(); setTimeout(() => $('catGrid').scrollIntoView({ behavior: 'smooth' }), 80); }
    if (go === 'pick') { if ($('picker')) { $('opts').style.display = 'none'; $('picker').classList.add('open'); smartPanel(); } }
    if (go === 'cart') { if ($('drawer')) { updateCart(); $('drawer').classList.add('open'); } }
    if (go === 'track') { if ($('trackbox')) { $('trackbox').classList.add('open'); renderTrack(); } }
  }));
  const syncNavCart = () => { const n = cartCount(); const el = $('navCart'); if (el) el.textContent = n ? ' (' + n + ')' : ''; };
  setInterval(syncNavCart, 1000); syncNavCart();

  // ===== مشاركة موقع الزبون بموافقته =====
  (function () {
    const btn = $('getLocationBtn');
    if (!btn) return;
    const status = $('locationStatus');
    btn.addEventListener('click', () => {
      if (!window.isSecureContext) { status.textContent = 'افتح المنيو من رابط https (مثل https://dreamcity.gt.tc) حتى يشتغل تحديد الموقع.'; return; }
      if (!navigator.geolocation) { status.textContent = 'جهازك أو متصفحك لا يدعم تحديد الموقع؛ جرّب متصفحاً آخر.'; return; }
      btn.disabled = true; btn.textContent = '⏳ جاري تحديد موقعك...';
      status.textContent = 'اسمح للمتصفح بالوصول إلى موقعك عند ظهور رسالة الإذن.';
      const onOk = pos => {
        $('dLat').value = String(pos.coords.latitude);
        $('dLng').value = String(pos.coords.longitude);
        $('dAccuracy').value = String(Math.round(pos.coords.accuracy || 0));
        status.textContent = '✓ تم تحديد موقعك بنجاح' + (pos.coords.accuracy ? ' · دقة تقريبية ' + Math.round(pos.coords.accuracy) + ' متر' : '');
        btn.textContent = '✓ تم تحديد الموقع — اضغط للتحديث'; btn.disabled = false;
      };
      const onErr = (err, retried) => {
        if (!retried && err.code !== 1) {
          // محاولة ثانية بدقة أقل (أسرع وتنفع مع GPS الضعيف)
          navigator.geolocation.getCurrentPosition(onOk, e2 => onErr(e2, true), { enableHighAccuracy: false, timeout: 15000, maximumAge: 60000 });
          return;
        }
        const msg = err.code === 1 ? 'لم تسمح بمشاركة الموقع. من إعدادات المتصفح فعّل إذن الموقع لـ dreamcity.gt.tc، وتأكد إن خدمة الموقع في الجوال مفعّلة، ثم حاول مرة ثانية.'
          : err.code === 2 ? 'تعذر معرفة موقعك. شغّل GPS وحاول قرب مكان مفتوح.'
          : 'انتهت مهلة تحديد الموقع. حاول مرة ثانية.';
        status.textContent = msg; btn.textContent = '📍 إعادة تحديد موقعي'; btn.disabled = false;
      };
      navigator.geolocation.getCurrentPosition(onOk, e => onErr(e, false), { enableHighAccuracy: true, timeout: 20000, maximumAge: 0 });
    });
  })();
  // المميزات الصغيرة تظهر مباشرة تحت الشعار
  (function(){ const f=document.querySelector('.features'), lg=document.querySelector('.logo-stage'); if(f&&lg&&lg.parentNode) lg.parentNode.insertBefore(f, lg.nextSibling); })();

  updateCart();
</script>

<script>
(function(){
 const slider=document.querySelector('.dc-hero-slider');
 if(!slider) return;
 const slides=[...slider.querySelectorAll('.dc-slide')];
 const dots=[...slider.querySelectorAll('.dc-slide-dots i')];
 let current=0;
 setInterval(()=>{
   slides[current].classList.remove('active'); dots[current].classList.remove('active');
   current=(current+1)%slides.length;
   slides[current].classList.add('active'); dots[current].classList.add('active');
 },4500);
})();
</script>

</body>
</html>
