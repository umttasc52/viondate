<?php
// Azar-style matchmaking queue. POST modes: search, status, heartbeat, call-status, skip, leave.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'match-queue') {
 header('Cache-Control: no-store, private');
 $authHeader=(string)($_SERVER['HTTP_AUTHORIZATION']??'');
 if(!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i',$authHeader,$auth)){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'unauthorized']);exit;}
 $in=json_decode((string)file_get_contents('php://input'),true)?:[];
 $mode=(string)($in['mode']??'status');$gender=(string)($in['gender']??'any');
 if(!in_array($mode,['search','status','call-status','heartbeat','skip','leave'],true)){http_response_code(422);echo json_encode(['ok'=>false,'error'=>'invalid_mode']);exit;}
 if(!in_array($gender,['female','male','any'],true))$gender='any';
 try{
  $s=$pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' AND u.email_verified_at IS NOT NULL LIMIT 1");
  $s->execute([hash('sha256',$auth[1])]);$me=(int)$s->fetchColumn();
  if($me<1){http_response_code(401);echo json_encode(['ok'=>false,'error'=>'session_expired']);exit;}
  $profile=$pdo->prepare("SELECT p.user_id,p.gender FROM user_profiles p WHERE p.user_id=? AND p.first_name<>'' AND p.last_name<>'' AND p.bio<>'' AND p.city_name<>'' AND p.birth_date<=DATE_SUB(CURDATE(),INTERVAL 18 YEAR) AND (SELECT COUNT(*) FROM user_photos ph WHERE ph.user_id=p.user_id AND ph.slot BETWEEN 1 AND 4)>=2 AND (SELECT COUNT(*) FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=p.user_id)>=2");
  $profile->execute([$me]);
  $myProfile=$profile->fetch(PDO::FETCH_ASSOC);
  if(!$myProfile){http_response_code(409);echo json_encode(['ok'=>false,'error'=>'profile_incomplete']);exit;}
  $myGender=strtolower((string)($myProfile['gender']??''));
  $pdo->beginTransaction();
  $lock=$pdo->prepare('SELECT status,match_id,gender_filter FROM match_queue WHERE user_id=? FOR UPDATE');$lock->execute([$me]);$mine=$lock->fetch(PDO::FETCH_ASSOC);
  if($mode==='heartbeat'){
   $matchId=(int)($in['match_id']??0);
   $active=false;
   if($matchId>0 && $mine && $mine['status']==='matched' && (int)$mine['match_id']===$matchId){
    $touch=$pdo->prepare("UPDATE match_queue SET updated_at=NOW() WHERE user_id=? AND status='matched' AND match_id=?");
    $touch->execute([$me,$matchId]);
    $check=$pdo->prepare("SELECT id FROM matches WHERE id=? AND status='active' AND (user_one_id=? OR user_two_id=?) LIMIT 1");
    $check->execute([$matchId,$me,$me]);$active=(bool)$check->fetchColumn();
   }
   $pdo->commit();
   echo json_encode(['ok'=>true,'state'=>$active?'matched':'ended','match_id'=>$active?$matchId:0]);
   exit;
  }
  if($mode==='call-status'){
   $matchId=(int)($in['match_id']??0);
   $active=$pdo->prepare("SELECT id,user_one_id,user_two_id FROM matches WHERE id=? AND status='active' AND (user_one_id=? OR user_two_id=?) LIMIT 1");
   $active->execute([$matchId,$me,$me]);$match=$active->fetch(PDO::FETCH_ASSOC);
   $stillActive=0;
   if($match && $mine && $mine['status']==='matched' && (int)$mine['match_id']===$matchId){
    $touch=$pdo->prepare("UPDATE match_queue SET updated_at=NOW() WHERE user_id=? AND status='matched' AND match_id=?");
    $touch->execute([$me,$matchId]);
    $peerId=(int)$match['user_one_id']===$me?(int)$match['user_two_id']:(int)$match['user_one_id'];
    $peerQueue=$pdo->prepare("SELECT status,match_id,(updated_at>=DATE_SUB(NOW(),INTERVAL 45 SECOND)) AS heartbeat_fresh FROM match_queue WHERE user_id=? LIMIT 1");
    $peerQueue->execute([$peerId]);$peerState=$peerQueue->fetch(PDO::FETCH_ASSOC);
    if($peerState && $peerState['status']==='matched' && (int)$peerState['match_id']===$matchId && (int)$peerState['heartbeat_fresh']===1){
     $stillActive=$matchId;
    }else{
     $pdo->prepare("UPDATE matches SET status='ended' WHERE id=? AND status='active'")->execute([$matchId]);
     $pdo->prepare('DELETE FROM match_queue WHERE user_id=? AND match_id=?')->execute([$peerId,$matchId]);
    }
   }
   $pdo->commit();
   if($stillActive>0){echo json_encode(['ok'=>true,'state'=>'matched','match_id'=>$stillActive]);}
   else{echo json_encode(['ok'=>true,'state'=>'ended']);}
   exit;
  }
  if($mode==='status'){
   $touch=$pdo->prepare("UPDATE match_queue SET updated_at=NOW() WHERE user_id=? AND status='waiting'");
   $touch->execute([$me]);
   $lock->execute([$me]);$mine=$lock->fetch(PDO::FETCH_ASSOC);
  }
  if($mode==='leave'){
   $matchId=(int)($in['match_id']??0);if($matchId<1)$matchId=(int)($mine['match_id']??0);
   if($matchId>0){$end=$pdo->prepare("UPDATE matches SET status='ended' WHERE id=? AND status='active' AND (user_one_id=? OR user_two_id=?)");$end->execute([$matchId,$me,$me]);}
   $del=$pdo->prepare('DELETE FROM match_queue WHERE user_id=?');$del->execute([$me]);$pdo->commit();echo json_encode(['ok'=>true,'state'=>'left']);exit;
  }
  if($mode==='skip'){
   $matchId=(int)($in['match_id']??0);if($matchId<1)$matchId=(int)($mine['match_id']??0);
   if($matchId>0){
    $peer=$pdo->prepare("SELECT CASE WHEN user_one_id=? THEN user_two_id ELSE user_one_id END FROM matches WHERE id=? AND status='active' AND (user_one_id=? OR user_two_id=?) LIMIT 1");
    $peer->execute([$me,$matchId,$me,$me]);$other=(int)$peer->fetchColumn();
    if($other>0){$pass=$pdo->prepare('INSERT IGNORE INTO user_passes(from_user_id,to_user_id) VALUES(?,?)');$pass->execute([$me,$other]);}
    $end=$pdo->prepare("UPDATE matches SET status='ended' WHERE id=? AND status='active' AND (user_one_id=? OR user_two_id=?)");$end->execute([$matchId,$me,$me]);
    $removePeer=$pdo->prepare('DELETE FROM match_queue WHERE match_id=? AND user_id<>?');$removePeer->execute([$matchId,$me]);
   }
   $up=$pdo->prepare("INSERT INTO match_queue(user_id,status,match_id,gender_filter) VALUES(?,'waiting',NULL,?) ON DUPLICATE KEY UPDATE status='waiting',match_id=NULL,gender_filter=VALUES(gender_filter),updated_at=NOW()");
   $up->execute([$me,$gender]);$mine=['status'=>'waiting','match_id'=>null,'gender_filter'=>$gender];
  } elseif($mode==='search'){
   $up=$pdo->prepare("INSERT INTO match_queue(user_id,status,match_id,gender_filter) VALUES(?,'waiting',NULL,?) ON DUPLICATE KEY UPDATE status=IF(status='matched',status,'waiting'),match_id=IF(status='matched',match_id,NULL),gender_filter=VALUES(gender_filter),updated_at=NOW()");
   $up->execute([$me,$gender]);
   $lock->execute([$me]);$mine=$lock->fetch(PDO::FETCH_ASSOC);
  }
  if($mine && $mine['status']==='matched' && $mine['match_id']){
   $currentMatchId=(int)$mine['match_id'];
   $check=$pdo->prepare("SELECT id,user_one_id,user_two_id FROM matches WHERE id=? AND status='active' AND (user_one_id=? OR user_two_id=?) LIMIT 1");
   $check->execute([$currentMatchId,$me,$me]);$match=$check->fetch(PDO::FETCH_ASSOC);
   if($match){
    $peerId=(int)$match['user_one_id']===$me?(int)$match['user_two_id']:(int)$match['user_one_id'];
    $peerQueue=$pdo->prepare("SELECT status,match_id,(updated_at>=DATE_SUB(NOW(),INTERVAL 45 SECOND)) AS heartbeat_fresh FROM match_queue WHERE user_id=? LIMIT 1");
    $peerQueue->execute([$peerId]);$peerState=$peerQueue->fetch(PDO::FETCH_ASSOC);
    if($peerState && $peerState['status']==='matched' && (int)$peerState['match_id']===$currentMatchId && (int)$peerState['heartbeat_fresh']===1){
     $pdo->commit();echo json_encode(['ok'=>true,'state'=>'matched','match_id'=>$currentMatchId]);exit;
    }
    $pdo->prepare("UPDATE matches SET status='ended' WHERE id=? AND status='active'")->execute([$currentMatchId]);
    $pdo->prepare('DELETE FROM match_queue WHERE user_id=? AND match_id=?')->execute([$peerId,$currentMatchId]);
   }
   $pdo->prepare("UPDATE match_queue SET status='waiting',match_id=NULL,gender_filter=?,updated_at=NOW() WHERE user_id=?")->execute([$gender,$me]);
   $mine=['status'=>'waiting','match_id'=>null,'gender_filter'=>$gender];
  }
  // Only match fully eligible adults with completed profiles and media.
  $candidateSql="SELECT q.user_id FROM match_queue q JOIN users u ON u.id=q.user_id JOIN user_profiles p ON p.user_id=u.id
   WHERE q.status='waiting' AND q.updated_at>=DATE_SUB(NOW(),INTERVAL 25 SECOND) AND q.user_id<>? AND u.status='active' AND u.email_verified_at IS NOT NULL
   AND p.birth_date<=DATE_SUB(CURDATE(),INTERVAL 18 YEAR) AND p.first_name<>'' AND p.last_name<>'' AND p.bio<>'' AND p.city_name<>''
   AND (SELECT COUNT(*) FROM user_photos ph WHERE ph.user_id=u.id AND ph.slot BETWEEN 1 AND 4)>=2
   AND (SELECT COUNT(*) FROM user_hobbies uh JOIN hobbies h ON h.id=uh.hobby_id AND h.is_active=1 WHERE uh.user_id=u.id)>=2
   AND NOT EXISTS(SELECT 1 FROM matches m WHERE m.status='active' AND (m.user_one_id=q.user_id OR m.user_two_id=q.user_id))
   AND (?='any' OR p.gender=CASE ? WHEN 'female' THEN 'female' ELSE 'male' END)
   AND (q.gender_filter='any' OR ?=CASE q.gender_filter WHEN 'female' THEN 'female' ELSE 'male' END)
   AND NOT EXISTS(SELECT 1 FROM user_passes ps WHERE (ps.from_user_id=? AND ps.to_user_id=q.user_id) OR (ps.from_user_id=q.user_id AND ps.to_user_id=?))
   ORDER BY q.updated_at ASC LIMIT 1 FOR UPDATE";
  $find=$pdo->prepare($candidateSql);$find->execute([$me,$gender,$gender,$myGender,$me,$me]);$other=(int)$find->fetchColumn();
  if($other>0){
   $ids=[min($me,$other),max($me,$other)];
   $create=$pdo->prepare("INSERT INTO matches(user_one_id,user_two_id,status,created_at) VALUES(?,?,'active',NOW())");$create->execute($ids);$matchId=(int)$pdo->lastInsertId();
   $pair=$pdo->prepare("UPDATE match_queue SET status='matched',match_id=?,updated_at=NOW() WHERE user_id IN (?,?) AND status='waiting'");$pair->execute([$matchId,$me,$other]);
   if($pair->rowCount()===2){$pdo->commit();echo json_encode(['ok'=>true,'state'=>'matched','match_id'=>$matchId]);exit;}
   $pdo->prepare("UPDATE matches SET status='ended' WHERE id=?")->execute([$matchId]);
  }
  $pdo->commit();echo json_encode(['ok'=>true,'state'=>'searching']);
 }catch(Throwable $e){if($pdo->inTransaction())$pdo->rollBack();error_log('[Viondate] match queue: '.$e->getMessage());http_response_code(503);echo json_encode(['ok'=>false,'error'=>'match_queue_unavailable']);}
 exit;
}
