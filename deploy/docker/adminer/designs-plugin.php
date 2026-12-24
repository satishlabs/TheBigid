<?php
require_once('plugins/designs.php');

class AdminerBigidDesigns extends AdminerDesigns {
  function css() {
    $selected = parent::css();
    return $selected ? $selected : array('adminer.css');
  }
}

return new AdminerBigidDesigns(array(
  'designs/bigid/adminer.css' => 'BIGID',
  'designs/slate/adminer.css' => 'Slate',
  'designs/midnight/adminer.css' => 'Midnight',
  'designs/nette/adminer.css' => 'Nette',
  'designs/rmsoft_blue/adminer.css' => 'Blue',
));
