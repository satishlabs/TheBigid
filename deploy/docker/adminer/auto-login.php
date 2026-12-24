<?php

if (!isset($_POST["auth"]) && !isset($_GET["pgsql"])) {
  $_POST["auth"] = array(
    "driver" => "pgsql",
    "server" => getenv("ADMINER_DEFAULT_SERVER") ?: "postgres",
    "username" => getenv("ADMINER_USER") ?: "bigid",
    "password" => getenv("ADMINER_PASSWORD") ?: "bigid",
    "db" => getenv("ADMINER_DB") ?: "bigid",
  );
  $_GET["db"] = getenv("ADMINER_DB") ?: "bigid";
}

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
}

return new AdminerBigidAutoLogin();
