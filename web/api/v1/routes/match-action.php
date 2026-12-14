<?php
// Record a pass or like; reciprocal likes create one active match.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'match-action') {
    header('Cache-Control: no-store, private');
    $authorization=(string)($_SERVER['HTTP_AUTHORIZATION']??'');
    if(!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i',$authorization,$auth)){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'unauthorized']);exit;}
    $input=json_decode((string)file_get_contents('php://input'),true);
    $target=filter_var($input['user_id']??null,FILTER_VALIDATE_INT);
    $decision=(string)($input['decision']??'');
    if(!$target||$target<1||!in_array($decision,['like','pass'],true)){http_response_code(422);echo json_encode(['ok'=>false,'error'=>'invalid_decision']);exit;}
    try{
        $s=$pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' AND u.email_verified_at IS NOT NULL LIMIT 1");
        $s->execute([hash('sha256',$auth[1])]);$me=(int)$s->fetchColumn();
        if($me<1){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'session_expired']);exit;}
        if($me===$target){http_response_code(422);echo json_encode(['ok'=>false,'error'=>'invalid_target']);exit;}
        $pdo->beginTransaction();
        $valid=$pdo->prepare("SELECT u.id FROM users u JOIN user_profiles p ON p.user_id=u.id WHERE u.id=? AND u.status='active' AND u.email_verified_at IS NOT NULL AND p.birth_date<=DATE_SUB(CURDATE(),INTERVAL 18 YEAR) AND (SELECT COUNT(*) FROM user_photos ph WHERE ph.user_id=u.id AND ph.slot BETWEEN 1 AND 4)>=2 AND (SELECT COUNT(*) FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=u.id)>=2");
        $valid->execute([$target]);
        if(!$valid->fetchColumn()){$pdo->rollBack();http_response_code(404);echo json_encode(['ok'=>false,'error'=>'profile_unavailable']);exit;}
        $pairLock=$pdo->prepare('SELECT id FROM users WHERE id IN (?,?) ORDER BY id FOR UPDATE');$pairLock->execute([min($me,$target),max($me,$target)]);$pairLock->fetchAll(PDO::FETCH_COLUMN);
        if($decision==='pass'){
            $q=$pdo->prepare('INSERT IGNORE INTO user_passes(from_user_id,to_user_id) VALUES(?,?)');$q->execute([$me,$target]);
            $pdo->commit();echo json_encode(['ok'=>true,'matched'=>false,'decision'=>'pass']);exit;
        }
        $q=$pdo->prepare('INSERT IGNORE INTO user_likes(from_user_id,to_user_id) VALUES(?,?)');$q->execute([$me,$target]);
        $reciprocal=$pdo->prepare('SELECT id FROM user_likes WHERE from_user_id=? AND to_user_id=? LIMIT 1');$reciprocal->execute([$target,$me]);
        $matched=(bool)$reciprocal->fetchColumn();$matchId=0;
        if($matched){
            $a=min($me,$target);$b=max($me,$target);
            $existing=$pdo->prepare("SELECT id FROM matches WHERE status='active' AND ((user_one_id=? AND user_two_id=?) OR (user_one_id=? AND user_two_id=?)) LIMIT 1");
            $existing->execute([$a,$b,$b,$a]);$matchId=(int)$existing->fetchColumn();
            if($matchId<1){$create=$pdo->prepare("INSERT INTO matches(user_one_id,user_two_id,status,created_at) VALUES(?,?,'active',NOW())");$create->execute([$a,$b]);$matchId=(int)$pdo->lastInsertId();}
        }
        $pdo->commit();echo json_encode(['ok'=>true,'matched'=>$matched,'match_id'=>$matchId]);
    }catch(Throwable $e){if($pdo->inTransaction())$pdo->rollBack();error_log('[Viondate] match action: '.$e->getMessage());http_response_code(503);echo json_encode(['ok'=>false,'error'=>'match_action_unavailable']);}
    exit;
}
