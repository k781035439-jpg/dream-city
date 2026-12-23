<?php
/* اتصال Supabase من الخادم فقط. لا تضع المفتاح السري في JavaScript. */
function dc_supabase_config(): array {
    static $cfg = null;
    if ($cfg !== null) return $cfg;
    $file = __DIR__ . '/supabase_config.php';
    $loaded = is_file($file) ? require $file : [];
    $cfg = is_array($loaded) ? $loaded : [];
    return $cfg;
}

function dc_supabase_enabled(): bool {
    $c = dc_supabase_config();
    $url = trim((string)($c['url'] ?? ''));
    $key = trim((string)($c['service_role_key'] ?? ''));
    return filter_var($url, FILTER_VALIDATE_URL) !== false
        && str_starts_with($url, 'https://')
        && $key !== ''
        && !str_contains($key, 'ضع_مفتاح')
        && !str_contains($key, 'PASTE_');
}

function dc_supabase_request(string $method, string $path, ?array $body = null, string $prefer = ''): array {
    if (!dc_supabase_enabled()) return ['_error' => 'إعداد Supabase غير مكتمل'];
    $c = dc_supabase_config();
    $url = rtrim((string)$c['url'], '/') . '/rest/v1/' . ltrim($path, '/');
    $headers = [
        'apikey: ' . trim((string)$c['service_role_key']),
        'Authorization: Bearer ' . trim((string)$c['service_role_key']),
        'Content-Type: application/json',
        'Accept: application/json',
    ];
    if ($prefer !== '') $headers[] = 'Prefer: ' . $prefer;
    $payload = $body === null ? null : json_encode($body, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    if ($payload === false) return ['_error' => 'تعذر تجهيز بيانات الموقع'];

    if (function_exists('curl_init')) {
        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_CUSTOMREQUEST => strtoupper($method),
            CURLOPT_HTTPHEADER => $headers,
            CURLOPT_CONNECTTIMEOUT => 8,
            CURLOPT_TIMEOUT => 15,
        ]);
        if ($payload !== null) curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
        $result = curl_exec($ch);
        $status = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        $curlError = curl_error($ch);
        curl_close($ch);
        if ($result === false) return ['_error' => 'تعذر الاتصال بخدمة Supabase', '_transport' => $curlError];
    } else {
        $opts = ['http' => [
            'method' => strtoupper($method),
            'header' => implode("\r\n", $headers),
            'ignore_errors' => true,
            'timeout' => 15,
        ]];
        if ($payload !== null) $opts['http']['content'] = $payload;
        $result = @file_get_contents($url, false, stream_context_create($opts));
        if ($result === false) return ['_error' => 'تعذر الاتصال بخدمة Supabase'];
        $status = 0;
        foreach (($http_response_header ?? []) as $h) {
            if (preg_match('~^HTTP/\\S+\\s+(\\d+)~', $h, $m)) $status = (int)$m[1];
        }
    }

    if ($status < 200 || $status >= 300) {
        return ['_error' => 'Supabase HTTP ' . $status];
    }
    if ($result === '') return [];
    $decoded = json_decode($result, true);
    return is_array($decoded) ? $decoded : ['_error' => 'استجابة غير مفهومة من Supabase'];
}

function dc_supabase_save_driver_location(string $id, string $driver, float $lat, float $lng): array {
    return dc_supabase_request('POST', 'driver_locations?on_conflict=order_id', [[
        'order_id' => $id,
        'driver_name' => $driver,
        'latitude' => $lat,
        'longitude' => $lng,
        'updated_at' => gmdate('c'),
    ]], 'resolution=merge-duplicates,return=minimal');
}

function dc_supabase_get_driver_location(string $id): ?array {
    $rows = dc_supabase_request('GET', 'driver_locations?select=order_id,driver_name,latitude,longitude,updated_at&order_id=eq.' . rawurlencode($id) . '&limit=1');
    if (isset($rows['_error'])) return $rows;
    return (isset($rows[0]) && is_array($rows[0])) ? $rows[0] : null;
}
