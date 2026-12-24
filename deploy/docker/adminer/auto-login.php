<?php

class AdminerBigidAutoLogin {
  function credentials() {
    return array(
      getenv('ADMINER_DEFAULT_SERVER') ?: 'postgres',
      getenv('ADMINER_USER') ?: 'bigid',
      getenv('ADMINER_PASSWORD') ?: 'bigid'
    );
  }

  function login($login, $password) {
    return true;
  }

  function database() {
    return getenv('ADMINER_DB') ?: 'bigid';
  }

  function loginForm() {
    if (!$_POST['auth']) {
      $server = htmlspecialchars(getenv('ADMINER_DEFAULT_SERVER') ?: 'postgres', ENT_QUOTES);
      $user = htmlspecialchars(getenv('ADMINER_USER') ?: 'bigid', ENT_QUOTES);
      $password = htmlspecialchars(getenv('ADMINER_PASSWORD') ?: 'bigid', ENT_QUOTES);
      $db = htmlspecialchars(getenv('ADMINER_DB') ?: 'bigid', ENT_QUOTES);
      echo "<form action='' method='post' id='bigid-auto-login'>\n";
      echo "<input type='hidden' name='auth[driver]' value='pgsql'>\n";
      echo "<input type='hidden' name='auth[server]' value='{$server}'>\n";
      echo "<input type='hidden' name='auth[username]' value='{$user}'>\n";
      echo "<input type='hidden' name='auth[password]' value='{$password}'>\n";
      echo "<input type='hidden' name='auth[db]' value='{$db}'>\n";
      echo "</form>\n";
      echo "<script>document.getElementById('bigid-auto-login').submit();</script>\n";
      echo "<p>Opening the BIGID database...</p>\n";
      return true;
    }
  }
}

return new AdminerBigidAutoLogin();
