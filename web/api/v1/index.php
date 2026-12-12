<?php
declare(strict_types=1);
require_once __DIR__.'/../../app/core/bootstrap.php';
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: public, max-age=300');
header('X-Content-Type-Options: nosniff');

$action = (string)($_GET['action'] ?? 'health');
if ($action === 'health' && $_SERVER['REQUEST_METHOD'] === 'GET') {
    echo json_encode(['ok'=>true,'service'=>'viondate-api','version'=>'1.0.0'], JSON_UNESCAPED_UNICODE);
    exit;
}
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'languages') {
    try {
        $rows = $pdo->query('SELECT language_code,language_name,native_name,is_default FROM app_languages WHERE is_active=1 ORDER BY is_default DESC,language_name')->fetchAll();
        echo json_encode(['ok'=>true,'default'=>'en','languages'=>$rows], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        error_log('[Viondate] languages API: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'languages_unavailable']);
    }
    exit;
}
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'translations') {
    $code = strtolower(trim((string)($_GET['lang'] ?? 'en')));
    if (!preg_match('/^[a-z]{2,3}(?:-[a-z0-9]{2,8})*$/', $code)) {
        http_response_code(400); echo json_encode(['ok'=>false,'error'=>'invalid_language']); exit;
    }
    try {
        $q = $pdo->prepare('SELECT id FROM app_languages WHERE language_code=? AND is_active=1 LIMIT 1');
        $q->execute([$code]); $languageId = $q->fetchColumn();
        if (!$languageId) { http_response_code(404); echo json_encode(['ok'=>false,'error'=>'language_not_found']); exit; }
        $q = $pdo->prepare('SELECT translation_key,translation_value FROM app_translations WHERE language_id=? ORDER BY translation_key');
        $q->execute([(int)$languageId]);
        $translations = [];
        foreach ($q->fetchAll() as $row) $translations[$row['translation_key']] = $row['translation_value'];
        echo json_encode(['ok'=>true,'language'=>$code,'fallback'=>'en','translations'=>$translations], JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);
    } catch (Throwable $e) {
        error_log('[Viondate] translations API: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'translations_unavailable']);
    }
    exit;
}
http_response_code(404);
echo json_encode(['ok'=>false,'error'=>'not_found']);
