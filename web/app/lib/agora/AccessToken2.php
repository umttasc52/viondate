<?php
require_once __DIR__.'/Util.php';

class Service {
    public $type; public $privileges;
    public function __construct($serviceType) { $this->type=$serviceType; $this->privileges=[]; }
    public function addPrivilege($privilege,$expire) { $this->privileges[$privilege]=$expire; }
    public function getServiceType() { return $this->type; }
    public function pack() { return Util::packUint16($this->type).Util::packMapUint32($this->privileges); }
    public function unpack(&$data) { $this->privileges=Util::unpackMapUint32($data); }
}
class ServiceRtc extends Service {
    const SERVICE_TYPE=1, PRIVILEGE_JOIN_CHANNEL=1, PRIVILEGE_PUBLISH_AUDIO_STREAM=2, PRIVILEGE_PUBLISH_VIDEO_STREAM=3, PRIVILEGE_PUBLISH_DATA_STREAM=4;
    public $channelName; public $uid;
    public function __construct($channelName="",$uid="") { parent::__construct(self::SERVICE_TYPE); $this->channelName=$channelName; $this->uid=$uid; }
    public function pack() { return parent::pack().Util::packString($this->channelName).Util::packString($this->uid); }
    public function unpack(&$data) { parent::unpack($data); $this->channelName=Util::unpackString($data); $this->uid=Util::unpackString($data); }
}
class AccessToken2 {
    const VERSION="007", VERSION_LENGTH=3;
    public $appCert,$appId,$expire,$issueTs,$salt,$services=[];
    public function __construct($appId="",$appCert="",$expire=900) { $this->appId=$appId; $this->appCert=$appCert; $this->expire=$expire; $this->issueTs=time(); $this->salt=random_int(1,99999999); }
    public function addService($service) { $this->services[]=$service; }
    public function build() {
        if(!self::isUUid($this->appId)||!self::isUUid($this->appCert)||count($this->services)===0) return "";
        $services=$this->services;
        usort($services,function($a,$b){return $a->getServiceType()<=>$b->getServiceType();});
        $data=Util::packString($this->appId).Util::packUint32($this->issueTs).Util::packUint32($this->expire).Util::packUint32($this->salt).Util::packUint16(count($services));
        foreach($services as $service) $data.=$service->pack();
        $hh=hash_hmac("sha256",$this->appCert,Util::packUint32($this->issueTs),true);
        $signing=hash_hmac("sha256",$hh,Util::packUint32($this->salt),true);
        $signature=hash_hmac("sha256",$data,$signing,true);
        return self::VERSION.base64_encode(zlib_encode(Util::packString($signature).$data,ZLIB_ENCODING_DEFLATE));
    }
    public static function isUUid($str) { return strlen($str)===32&&ctype_xdigit($str); }
}
