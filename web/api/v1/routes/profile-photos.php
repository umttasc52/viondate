<?php
// Viondate API routes: list and upload private profile photos.
if (($action === 'profile-photos' && $_SERVER['REQUEST_METHOD'] === 'GET')
    || ($action === 'upload-profile-photo' && $_SERVER['REQUEST_METHOD'] === 'POST')) {
    header('Cache-Control: no-store, private');
    header('Pragma: no-cache');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
    }
    $userId = 0;
    try {
        $session = $pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW()
            AND u.status='active' LIMIT 1");
        $session->execute([hash('sha256', $matches[1])]);
        $userId = (int)$session->fetchColumn();
        if ($userId < 1) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit; }

        if ($action === 'profile-photos') {
            $q = $pdo->prepare('SELECT id,slot,byte_size,width,height FROM user_photos WHERE user_id=? AND slot BETWEEN 1 AND 4 ORDER BY slot ASC');
            $q->execute([$userId]);
            $items = [];
            foreach ($q->fetchAll() as $row) {
                $items[] = [
                    'id'=>(int)$row['id'], 'slot'=>(int)$row['slot'],
                    'url'=>'https://mobilprof.store/viondate/api/v1/?action=profile-photo&photo_id='.(int)$row['id'],
                    'size'=>(int)$row['byte_size'], 'width'=>(int)$row['width'], 'height'=>(int)$row['height']
                ];
            }
            echo json_encode(['ok'=>true,'items'=>$items], JSON_UNESCAPED_SLASHES); exit;
        }

        if (viondate_api_rate_limited('upload-profile-photo', 12, 60)) {
            http_response_code(429); echo json_encode(['ok'=>false,'error'=>'too_many_requests']); exit;
        }
        if (!extension_loaded('gd') || !function_exists('imagewebp') || !function_exists('imagecreatefromstring')) {
            http_response_code(503); echo json_encode(['ok'=>false,'error'=>'image_processing_unavailable']); exit;
        }
        $slot = filter_var($_POST['slot'] ?? null, FILTER_VALIDATE_INT);
        if ($slot === false || $slot === null || $slot < 1 || $slot > 4 || !isset($_FILES['photo'])) {
            http_response_code(422); echo json_encode(['ok'=>false,'error'=>'invalid_photo']); exit;
        }
        $file = $_FILES['photo'];
        if (($file['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_OK
            || !is_uploaded_file((string)$file['tmp_name'])
            || (int)$file['size'] < 1 || (int)$file['size'] > 8*1024*1024) {
            http_response_code(422); echo json_encode(['ok'=>false,'error'=>'photo_size_invalid']); exit;
        }
        $info = @getimagesize((string)$file['tmp_name']);
        if (!$info || !in_array($info['mime'] ?? '', ['image/jpeg','image/png','image/webp'], true)
            || (int)$info[0] < 200 || (int)$info[1] < 200 || (int)$info[0] > 6000 || (int)$info[1] > 6000 || (int)$info[0]*(int)$info[1] > 20000000) {
            http_response_code(422); echo json_encode(['ok'=>false,'error'=>'photo_dimensions_invalid']); exit;
        }
        $sourceBytes = file_get_contents((string)$file['tmp_name']);
        $image = $sourceBytes === false ? false : @imagecreatefromstring($sourceBytes);
        unset($sourceBytes);
        if (!$image) { http_response_code(415); echo json_encode(['ok'=>false,'error'=>'invalid_image']); exit; }
        $width = imagesx($image); $height = imagesy($image);
        $scale = min(1, 2400 / max($width, $height));
        if ($scale < 1) {
            $newWidth = max(1, (int)round($width*$scale)); $newHeight = max(1, (int)round($height*$scale));
            $resized = imagecreatetruecolor($newWidth, $newHeight);
            imagealphablending($resized, false); imagesavealpha($resized, true);
            imagecopyresampled($resized, $image, 0,0,0,0,$newWidth,$newHeight,$width,$height);
            imagedestroy($image); $image = $resized; $width = $newWidth; $height = $newHeight;
        }
        $encoded = tempnam(sys_get_temp_dir(), 'viondate-photo-');
        if ($encoded === false || !imagewebp($image, $encoded, 82)) {
            imagedestroy($image); if ($encoded) @unlink($encoded);
            throw new RuntimeException('Image encoding failed');
        }
        imagedestroy($image);
        $encodedSize = filesize($encoded);
        if (!$encodedSize || $encodedSize > 5*1024*1024) {
            @unlink($encoded); http_response_code(422); echo json_encode(['ok'=>false,'error'=>'processed_photo_too_large']); exit;
        }
        $storageRoot = dirname(__DIR__, 3).'/storage/profile-photos';
        $userDirectory = $storageRoot.'/'.$userId;
        if (!is_dir($userDirectory) && !mkdir($userDirectory, 0700, true) && !is_dir($userDirectory)) {
            @unlink($encoded); throw new RuntimeException('Private photo directory unavailable');
        }
        @chmod($userDirectory, 0700);
        $storageKey = bin2hex(random_bytes(24)).'.webp';
        $target = $userDirectory.'/'.$storageKey;
        if (!rename($encoded, $target)) { @unlink($encoded); throw new RuntimeException('Cannot store processed image'); }
        @chmod($target, 0600);
        try {
            $pdo->beginTransaction();
            $lock = $pdo->prepare('SELECT id FROM users WHERE id=? FOR UPDATE');
            $lock->execute([$userId]);
            if (!$lock->fetchColumn()) throw new RuntimeException('Account unavailable');
            $count = $pdo->prepare('SELECT COUNT(*) FROM user_photos WHERE user_id=? AND slot BETWEEN 1 AND 4');
            $count->execute([$userId]);
            if ((int)$count->fetchColumn() >= 4) {
                $pdo->rollBack(); @unlink($target);
                http_response_code(409); echo json_encode(['ok'=>false,'error'=>'photo_limit_reached']); exit;
            }
            $occupied = $pdo->prepare('SELECT id FROM user_photos WHERE user_id=? AND slot=? FOR UPDATE');
            $occupied->execute([$userId,$slot]);
            if ($occupied->fetchColumn()) {
                $pdo->rollBack(); @unlink($target);
                http_response_code(409); echo json_encode(['ok'=>false,'error'=>'photo_slot_occupied']); exit;
            }
            $insert = $pdo->prepare("INSERT INTO user_photos(user_id,slot,public_url,storage_key,byte_size,width,height,created_at,updated_at)
                VALUES(?,?, '', ?, ?, ?, ?, NOW(), NOW())");
            $insert->execute([$userId,$slot,$storageKey,(int)$encodedSize,$width,$height]);
            $photoId = (int)$pdo->lastInsertId();
            viondate_refresh_profile_completion($pdo,$userId);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) $pdo->rollBack();
            @unlink($target); throw $e;
        }
        echo json_encode(['ok'=>true,'id'=>$photoId,'slot'=>$slot,'url'=>'https://mobilprof.store/viondate/api/v1/?action=profile-photo&photo_id='.$photoId,'size'=>(int)$encodedSize], JSON_UNESCAPED_SLASHES);
    } catch (Throwable $e) {
        error_log('[Viondate] profile photo: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'profile_photo_unavailable']);
    }
    exit;
}
