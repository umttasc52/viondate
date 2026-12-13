<?php
// Viondate API route: legal
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'legal') {
    try {
        $q = $pdo->query("SELECT setting_key,setting_value FROM app_settings WHERE setting_key IN ('terms_url','privacy_url')");
        $links = ['terms_url'=>'','privacy_url'=>''];
        foreach ($q->fetchAll() as $row) {
            $key = (string)$row['setting_key'];
            $value = trim((string)$row['setting_value']);
            if (isset($links[$key]) && filter_var($value, FILTER_VALIDATE_URL) && strtolower((string)parse_url($value, PHP_URL_SCHEME)) === 'https') {
                $links[$key] = $value;
            }
        }
        echo json_encode(['ok'=>true,'terms_url'=>$links['terms_url'],'privacy_url'=>$links['privacy_url']], JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);
    } catch (Throwable $e) {
        error_log('[Viondate] legal links API: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'legal_links_unavailable']);
    }
    exit;
}
