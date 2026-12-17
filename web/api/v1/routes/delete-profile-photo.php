<?php
// Delete a photo while serializing all per-user gallery mutations.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'delete-profile-photo') {
    header('Cache-Control: no-store, private');
    $authorization=(string)($_SERVER['HTTP_AUTHORIZATION']??'');
    $input=json_decode((string)file_get_contents('php://input'),true);
    $slot=filter_var(is_array($input)?($input['slot']??null):null,FILTER_VALIDATE_INT);
    if(!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i',$authorization,$matches)||$slot===false||$slot===null||$slot<1||$slot>4){
        http_response_code(422);echo json_encode(['ok'=>false,'error'=>'invalid_request']);exit;
    }
    try{
        $q=$pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
        $q->execute([hash('sha256',$matches[1])]);$userId=(int)$q->fetchColumn();
        if($userId<1){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'session_expired']);exit;}
        $pdo->beginTransaction();
        $lock=$pdo->prepare('SELECT id FROM users WHERE id=? FOR UPDATE');$lock->execute([$userId]);
        if(!$lock->fetchColumn())throw new RuntimeException('Account unavailable');
        $find=$pdo->prepare('SELECT id,slot,storage_key FROM user_photos WHERE user_id=? AND slot=? FOR UPDATE');
        $find->execute([$userId,$slot]);$photo=$find->fetch();
        if(!$photo){$pdo->rollBack();http_response_code(404);echo json_encode(['ok'=>false,'error'=>'photo_not_found']);exit;}
        $count=$pdo->prepare('SELECT COUNT(*) FROM user_photos WHERE user_id=? AND slot BETWEEN 1 AND 4');$count->execute([$userId]);$photoCount=(int)$count->fetchColumn();
        if($photoCount<=2){$pdo->rollBack();http_response_code(409);echo json_encode(['ok'=>false,'error'=>'minimum_two_photos_required']);exit;}
        $pdo->prepare('DELETE FROM user_photos WHERE id=? AND user_id=?')->execute([(int)$photo['id'],$userId]);
        viondate_refresh_profile_completion($pdo,$userId);
        $pdo->commit();
        if(!empty($photo['storage_key'])){
            $file=dirname(__DIR__,3).'/storage/profile-photos/'.$userId.'/'.basename((string)$photo['storage_key']);
            if(is_file($file))@unlink($file);
        }
        echo json_encode(['ok'=>true,'remaining'=>$photoCount-1]);
    }catch(Throwable $e){
        if($pdo->inTransaction())$pdo->rollBack();
        error_log('[Viondate] delete profile photo: '.$e->getMessage());
        http_response_code(503);echo json_encode(['ok'=>false,'error'=>'photo_delete_unavailable']);
    }
    exit;
}
