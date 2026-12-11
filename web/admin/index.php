<?php
declare(strict_types=1);require_once __DIR__.'/../app/core/bootstrap.php';header('Location: '.app_url(empty($_SESSION['admin_id'])?'/admin/login.php':'/admin/dashboard.php'));exit;
