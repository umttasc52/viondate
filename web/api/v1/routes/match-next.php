<?php
// Authenticated discovery: return one eligible profile, excluding prior decisions and active matches.
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'match-next') {
    header('Cache-Control: no-store, private');
    $authorization=(string)($_SERVER['HTTP_AUTHORIZATION']??'');
    if(!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i',$authorization,$auth)){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'unauthorized']);exit;}
    $gender=trim((string)($_GET['gender']??'any'));
    if(!in_array($gender,['female','male','any'],true)){$gender='any';}
    try{
        $session=$pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' AND u.email_verified_at IS NOT NULL LIMIT 1");
        $session->execute([hash('sha256',$auth[1])]);$userId=(int)$session->fetchColumn();
        if($userId<1){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'session_expired']);exit;}
        $own=$pdo->prepare("SELECT p.gender,p.city_name,p.first_name,p.last_name,p.bio,p.birth_date FROM user_profiles p WHERE p.user_id=?");
        $own->execute([$userId]);$me=$own->fetch();
        if(!$me || trim((string)$me['first_name'])==='' || trim((string)$me['last_name'])==='' || trim((string)$me['bio'])==='' || empty($me['gender']) || empty($me['city_name']) || empty($me['birth_date'])){
            http_response_code(409);echo json_encode(['ok'=>false,'error'=>'profile_incomplete']);exit;
        }
        $ownPhotos=$pdo->prepare('SELECT COUNT(*) FROM user_photos WHERE user_id=? AND slot BETWEEN 1 AND 4');$ownPhotos->execute([$userId]);
        $ownHobbies=$pdo->prepare('SELECT COUNT(*) FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=?');$ownHobbies->execute([$userId]);
        if((int)$ownPhotos->fetchColumn()<2 || (int)$ownHobbies->fetchColumn()<2){http_response_code(409);echo json_encode(['ok'=>false,'error'=>'profile_incomplete']);exit;}
        $genderSql=$gender==='any'?'':" AND p.gender = :gender ";
        $sql="SELECT u.id,p.first_name,p.last_name,p.bio,p.city_name,p.birth_date,p.gender
            FROM users u JOIN user_profiles p ON p.user_id=u.id
            WHERE u.status='active' AND u.email_verified_at IS NOT NULL AND u.id<>:me
            AND p.birth_date IS NOT NULL AND p.birth_date<=DATE_SUB(CURDATE(),INTERVAL 18 YEAR)
            AND p.first_name<>'' AND p.last_name<>'' AND p.bio<>'' AND p.city_name<>''
            AND (SELECT COUNT(*) FROM user_photos ph WHERE ph.user_id=u.id AND ph.slot BETWEEN 1 AND 4)>=2
            AND (SELECT COUNT(*) FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=u.id)>=2
            AND NOT EXISTS(SELECT 1 FROM user_likes l WHERE l.from_user_id=:me2 AND l.to_user_id=u.id)
            AND NOT EXISTS(SELECT 1 FROM user_passes ps WHERE ps.from_user_id=:me3 AND ps.to_user_id=u.id)
            AND NOT EXISTS(SELECT 1 FROM matches m WHERE m.status='active' AND (m.user_one_id=:me4 OR m.user_two_id=:me5) AND (m.user_one_id=u.id OR m.user_two_id=u.id))
            $genderSql
            ORDER BY RAND() LIMIT 1";
        $q=$pdo->prepare($sql);$params=[':me'=>$userId,':me2'=>$userId,':me3'=>$userId,':me4'=>$userId,':me5'=>$userId];
        if($gender!=='any')$params[':gender']=$gender==='female'?'Female':'Male';
        $q->execute($params);$candidate=$q->fetch();
        if(!$candidate){echo json_encode(['ok'=>true,'found'=>false]);exit;}
        $candidate['id']=(int)$candidate['id'];
        $birth=new DateTimeImmutable((string)$candidate['birth_date']);$candidate['age']=$birth->diff(new DateTimeImmutable('today'))->y;unset($candidate['birth_date'],$candidate['gender']);
        $h=$pdo->prepare("SELECT h.name FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=? ORDER BY h.sort_order,h.name");$h->execute([$candidate['id']]);$candidate['hobbies']=$h->fetchAll(PDO::FETCH_COLUMN);
        echo json_encode(['ok'=>true,'found'=>true,'candidate'=>$candidate],JSON_UNESCAPED_UNICODE);
    }catch(Throwable $e){error_log('[Viondate] match next: '.$e->getMessage());http_response_code(503);echo json_encode(['ok'=>false,'error'=>'match_search_unavailable']);}
    exit;
}
