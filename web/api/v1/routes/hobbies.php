<?php
// Viondate API routes: public active hobby list and authenticated user selections.
if ($action === 'hobbies') {
    header('Cache-Control: no-store');
    if ($_SERVER['REQUEST_METHOD'] === 'GET') {
        try {
            $userId = 0;
            $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
            if (preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
                $session = $pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
                $session->execute([hash('sha256', $matches[1])]);
                $userId = (int)$session->fetchColumn();
            }
            $q = $pdo->query("SELECT id,name,icon FROM hobbies WHERE is_active=1 ORDER BY sort_order ASC,name ASC");
            $items = $q->fetchAll();
            foreach ($items as &$item) $item['id'] = (int)$item['id'];
            unset($item);
            $selected = [];
            if ($userId > 0) {
                $s = $pdo->prepare("SELECT uh.hobby_id FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=? ORDER BY uh.hobby_id");
                $s->execute([$userId]);
                $selected = array_map('intval', $s->fetchAll(PDO::FETCH_COLUMN));
            }
            echo json_encode(['ok'=>true,'items'=>$items,'selected_ids'=>$selected], JSON_UNESCAPED_UNICODE);
        } catch (Throwable $e) {
            error_log('[Viondate] hobbies list: '.$e->getMessage());
            http_response_code(503); echo json_encode(['ok'=>false,'error'=>'hobbies_unavailable']);
        }
        exit;
    }
    if ($_SERVER['REQUEST_METHOD'] === 'POST') {
        $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
        if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
            http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
        }
        $input = json_decode((string)file_get_contents('php://input'), true);
        $ids = $input['hobby_ids'] ?? null;
        if (!is_array($ids) || count($ids) < 2 || count($ids) > 5) {
            http_response_code(422); echo json_encode(['ok'=>false,'error'=>'invalid_hobbies']); exit;
        }
        $ids = array_values(array_unique(array_filter(array_map(static function($v) {
            return filter_var($v, FILTER_VALIDATE_INT, ['options'=>['min_range'=>1]]) ?: 0;
        }, $ids))));
        if (count($ids) < 2 || count($ids) > 5) {
            http_response_code(422); echo json_encode(['ok'=>false,'error'=>'invalid_hobbies']); exit;
        }
        try {
            $session = $pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
            $session->execute([hash('sha256', $matches[1])]);
            $userId = (int)$session->fetchColumn();
            if ($userId < 1) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit; }
            if ($ids) {
                $marks = implode(',', array_fill(0, count($ids), '?'));
                $check = $pdo->prepare("SELECT COUNT(*) FROM hobbies WHERE is_active=1 AND id IN ($marks)");
                $check->execute($ids);
                if ((int)$check->fetchColumn() !== count($ids)) {
                    http_response_code(422); echo json_encode(['ok'=>false,'error'=>'invalid_hobbies']); exit;
                }
            }
            $pdo->beginTransaction();
            $pdo->prepare('DELETE FROM user_hobbies WHERE user_id=?')->execute([$userId]);
            if ($ids) {
                $insert = $pdo->prepare('INSERT INTO user_hobbies(user_id,hobby_id) VALUES(?,?)');
                foreach ($ids as $id) $insert->execute([$userId,$id]);
            }
            viondate_refresh_profile_completion($pdo,$userId);
            $pdo->commit();
            echo json_encode(['ok'=>true,'status'=>'hobbies_updated','selected_ids'=>$ids], JSON_UNESCAPED_UNICODE);
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) $pdo->rollBack();
            error_log('[Viondate] hobbies update: '.$e->getMessage());
            http_response_code(503); echo json_encode(['ok'=>false,'error'=>'hobbies_update_failed']);
        }
        exit;
    }
}
