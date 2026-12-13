<?php
declare(strict_types=1);
return [
    'db' => [
        'host' => 'localhost',
        'name' => 'CPANEL_DATABASE_NAME',
        'user' => 'CPANEL_DATABASE_USER',
        'pass' => 'CHANGE_TO_LONG_RANDOM_PASSWORD',
        'charset' => 'utf8mb4',
    ],
    'app' => [
        'timezone' => 'Europe/Istanbul',
        'mail_from' => 'support@mobilprof.store',
        'smtp_host' => 'smtp.turkticaret.net',
        'smtp_port' => 465,
        'smtp_encryption' => 'ssl',
        'smtp_username' => 'support@mobilprof.store',
        'smtp_password' => 'SET_IN_SERVER_LOCAL_CONFIG_ONLY',
    ],
];
