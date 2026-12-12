<?php
declare(strict_types=1);

/**
 * Minimal authenticated SMTP sender for TürkTicaret corporate email.
 * Credentials are read from app/config/local.php and must never be committed.
 */
function viondate_send_mail(array $config, string $to, string $subject, string $body): void
{
    $app = $config['app'] ?? [];
    $host = trim((string)($app['smtp_host'] ?? 'smtp.turkticaret.net'));
    $port = (int)($app['smtp_port'] ?? 465);
    $encryption = strtolower(trim((string)($app['smtp_encryption'] ?? 'ssl')));
    $username = trim((string)($app['smtp_username'] ?? ''));
    $password = (string)($app['smtp_password'] ?? '');
    $from = trim((string)($app['mail_from'] ?? $username));

    if ($host === '' || !in_array($port, [465, 587], true)
        || !in_array($encryption, ['ssl', 'tls'], true)
        || $username === '' || $password === ''
        || !filter_var($from, FILTER_VALIDATE_EMAIL)
        || !filter_var($to, FILTER_VALIDATE_EMAIL)) {
        throw new RuntimeException('SMTP configuration is incomplete or invalid.');
    }

    $transport = $encryption === 'ssl' ? 'ssl://' : 'tcp://';
    $socket = @stream_socket_client(
        $transport . $host . ':' . $port,
        $errno,
        $errstr,
        20,
        STREAM_CLIENT_CONNECT,
        stream_context_create(['ssl' => [
            'verify_peer' => true,
            'verify_peer_name' => true,
            'peer_name' => $host,
            ' SNI_enabled' => true,
        ]])
    );
    if (!$socket) {
        throw new RuntimeException('SMTP connection failed: ' . $errstr . ' (' . $errno . ')');
    }

    stream_set_timeout($socket, 20);
    $read = static function(array $expected) use ($socket): string {
        $response = '';
        do {
            $line = fgets($socket, 515);
            if ($line === false) {
                throw new RuntimeException('SMTP server closed the connection.');
            }
            $response .= $line;
            $more = isset($line[3]) && $line[3] === '-';
        } while ($more);
        $code = (int)substr($response, - (strlen(strrchr(rtrim($response), "\n") ?: rtrim($response)) - 1), 3);
        $last = preg_split("/\r?\n/", trim($response));
        $lastLine = (string)end($last);
        $code = (int)substr($lastLine, 0, 3);
        if (!in_array($code, $expected, true)) {
            throw new RuntimeException('SMTP response error: ' . trim($response));
        }
        return $response;
    };
    $write = static function(string $command) use ($socket): void {
        if (fwrite($socket, $command . "\r\n") === false) {
            throw new RuntimeException('SMTP command write failed.');
        }
    };

    try {
        $read([220]);
        $write('EHLO mobilprof.store');
        $read([250]);

        if ($encryption === 'tls') {
            $write('STARTTLS');
            $read([220]);
            if (!stream_socket_enable_crypto($socket, true, STREAM_CRYPTO_METHOD_TLS_CLIENT)) {
                throw new RuntimeException('SMTP STARTTLS negotiation failed.');
            }
            $write('EHLO mobilprof.store');
            $read([250]);
        }

        $write('AUTH LOGIN');
        $read([334]);
        $write(base64_encode($username));
        $read([334]);
        $write(base64_encode($password));
        $read([235]);

        $write('MAIL FROM:<' . $from . '>');
        $read([250]);
        $write('RCPT TO:<' . $to . '>');
        $read([250, 251]);
        $write('DATA');
        $read([354]);

        $headers = [
            'Date: ' . date(DATE_RFC2822),
            'From: Viondate <' . $from . '>',
            'To: <' . $to . '>',
            'Subject: =?UTF-8?B?' . base64_encode($subject) . '?=',
            'MIME-Version: 1.0',
            'Content-Type: text/plain; charset=UTF-8',
            'Content-Transfer-Encoding: base64',
        ];
        $message = implode("\r\n", $headers) . "\r\n\r\n" . chunk_split(base64_encode($body));
        $message = preg_replace('/(?m)^\./', '..', $message) ?? $message;
        fwrite($socket, $message . "\r\n.\r\n");
        $read([250]);
        $write('QUIT');
        $read([221]);
    } finally {
        fclose($socket);
    }
}
