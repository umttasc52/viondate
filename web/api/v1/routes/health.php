<?php
// Viondate API route: health
if ($action === 'health' && $_SERVER['REQUEST_METHOD'] === 'GET') {
    echo json_encode(['ok'=>true,'service'=>'viondate-api','version'=>'1.0.0'], JSON_UNESCAPED_UNICODE);
    exit;
}


