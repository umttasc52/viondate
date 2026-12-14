<?php
// Viondate API route: issue a short-lived Agora RTC token for an existing active match.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'agora-token') {
    header('Cache-Control: no-store, private');
    $authorization=(string)($_SERVER['HTTP_AUTHORIZATION']??'');
    if(!preg_match('/^Bearer\s+([a-f0-9]{64})$/i',$authorization,$matches)){
        http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
    }
    $input=json_decode((string)file_get_contents('php://input'),true);
    $matchId=filter_var($input['match_id']??null,FILTER_VALIDATE_INT);
    if(!$matchId||$matchId<1){http_response_code(422);echo json_encode(['ok'=>false,'error'=>'invalid_match']);exit;}
    try {
        if(function_exists('viondate_api_rate_limited')&&viondate_api_rate_limited('agora-token',30,10)){
            http_response_code(429);echo json_encode(['ok'=>false,'error'=>'too_many_requests']);exit;
        }
        $session=$pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
        $session->execute([hash('sha256',$matches[1])]);
        $userId=(int)$session->fetchColumn();
        if($userId<1){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'session_expired']);exit;}

        $match=$pdo->prepare("SELECT id FROM matches WHERE id=? AND status='active'
            AND (user_one_id=? OR user_two_id=?) LIMIT 1");
        $match->execute([$matchId,$userId,$userId]);
        if(!$match->fetchColumn()){http_response_code(403);echo json_encode(['ok'=>false,'error'=>'match_unavailable']);exit;}

        $agora=$config['agora']??[];
        $appId=trim((string)($agora['app_id']??''));
        $certificate=trim((string)($agora['app_certificate']??''));
        if(!preg_match('/^[a-f0-9]{32}$/i',$appId)||!preg_match('/^[a-f0-9]{32}$/i',$certificate)){
            http_response_code(503);echo json_encode(['ok'=>false,'error'=>'agora_not_configured']);exit;
        }
        if($userId>2147483647){http_response_code(503);echo json_encode(['ok'=>false,'error'=>'agora_uid_out_of_range']);exit;}
        require_once __DIR__.'/../../../app/lib/agora/RtcTokenBuilder2.php';
        $channel='viondate_match_'.$matchId;
        $uid=$userId;
        $ttl=1800;
        $token=RtcTokenBuilder2::buildTokenWithUid($appId,$certificate,$channel,$uid,RtcTokenBuilder2::ROLE_PUBLISHER,$ttl,$ttl);
        if($token===''){throw new RuntimeException('Agora token generation failed');}
        echo json_encode(['ok'=>true,'app_id'=>$appId,'channel'=>$channel,'uid'=>$uid,'token'=>$token,'expires_in'=>$ttl],JSON_UNESCAPED_SLASHES);
    } catch(Throwable $e) {
        error_log('[Viondate] Agora token: '.$e->getMessage());
        http_response_code(503);echo json_encode(['ok'=>false,'error'=>'agora_token_unavailable']);
    }
    exit;
}
