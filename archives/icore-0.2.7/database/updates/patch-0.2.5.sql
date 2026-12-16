SET FOREIGN_KEY_CHECKS=0;

-- ----------------------------
-- Table structure for `gmcommands` && Commands
-- ----------------------------
DROP TABLE IF EXISTS `gmcommands`;
CREATE TABLE `gmcommands` (
  `command` varchar(255) NOT NULL DEFAULT '',
  `gmlevel` int(11) NOT NULL DEFAULT '1',
  PRIMARY KEY (`command`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;

-- ----------------------------
-- Records of gmcommands
-- ----------------------------
INSERT INTO `gmcommands` VALUES ('ADDENDFIGHTACTION', '4');
INSERT INTO `gmcommands` VALUES ('ADDFIGHTPOS', '4');
INSERT INTO `gmcommands` VALUES ('ADDJOBXP', '2');
INSERT INTO `gmcommands` VALUES ('ADDMOUNTPARK', '4');
INSERT INTO `gmcommands` VALUES ('ADDNPC', '4');
INSERT INTO `gmcommands` VALUES ('ADDNPCITEM', '4');
INSERT INTO `gmcommands` VALUES ('ADDREPONSEACTION', '4');
INSERT INTO `gmcommands` VALUES ('ADDTRIGGER', '4');
INSERT INTO `gmcommands` VALUES ('ALLCADEAU', '4');
INSERT INTO `gmcommands` VALUES ('ANNOUNCE', '2');
INSERT INTO `gmcommands` VALUES ('ARENA', '4');
INSERT INTO `gmcommands` VALUES ('BAN', '2');
INSERT INTO `gmcommands` VALUES ('BANIP', '3');
INSERT INTO `gmcommands` VALUES ('BLOCK', '4');
INSERT INTO `gmcommands` VALUES ('CADEAU', '4');
INSERT INTO `gmcommands` VALUES ('CAPITAL', '3');
INSERT INTO `gmcommands` VALUES ('CREATEGUILD', '1');
INSERT INTO `gmcommands` VALUES ('DEBUG', '1');
INSERT INTO `gmcommands` VALUES ('DEBUGS', '4');
INSERT INTO `gmcommands` VALUES ('DELETETHREADS', '4');
INSERT INTO `gmcommands` VALUES ('DELFIGHTPOS', '4');
INSERT INTO `gmcommands` VALUES ('DELNPC', '4');
INSERT INTO `gmcommands` VALUES ('DELNPCITEM', '4');
INSERT INTO `gmcommands` VALUES ('DELTRIGGER', '4');
INSERT INTO `gmcommands` VALUES ('DEMORPH', '1');
INSERT INTO `gmcommands` VALUES ('DOACTION', '3');
INSERT INTO `gmcommands` VALUES ('EXIT', '3');
INSERT INTO `gmcommands` VALUES ('FULLHDV', '4');
INSERT INTO `gmcommands` VALUES ('GETCOORD', '4');
INSERT INTO `gmcommands` VALUES ('GOMAP', '1');
INSERT INTO `gmcommands` VALUES ('GONAME', '1');
INSERT INTO `gmcommands` VALUES ('HONOR', '3');
INSERT INTO `gmcommands` VALUES ('INFOS', '1');
INSERT INTO `gmcommands` VALUES ('ITEM', '3');
INSERT INTO `gmcommands` VALUES ('ITEMSET', '3');
INSERT INTO `gmcommands` VALUES ('KAMAS', '2');
INSERT INTO `gmcommands` VALUES ('KICK', '1');
INSERT INTO `gmcommands` VALUES ('LEARNJOB', '2');
INSERT INTO `gmcommands` VALUES ('LEARNSPELL', '3');
INSERT INTO `gmcommands` VALUES ('LEVEL', '3');
INSERT INTO `gmcommands` VALUES ('LISTTHREADS', '4');
INSERT INTO `gmcommands` VALUES ('LOCK', '4');
INSERT INTO `gmcommands` VALUES ('MAPANNOUNCE', '1');
INSERT INTO `gmcommands` VALUES ('MAPINFO', '1');
INSERT INTO `gmcommands` VALUES ('MORPH', '2');
INSERT INTO `gmcommands` VALUES ('MORPHITEM', '3');
INSERT INTO `gmcommands` VALUES ('MOVENPC', '4');
INSERT INTO `gmcommands` VALUES ('MUTE', '1');
INSERT INTO `gmcommands` VALUES ('MUTEMAP', '1');
INSERT INTO `gmcommands` VALUES ('NAMEANNOUNCE', '1');
INSERT INTO `gmcommands` VALUES ('NAMEGO', '1');
INSERT INTO `gmcommands` VALUES ('NEWITEM', '3');
INSERT INTO `gmcommands` VALUES ('PDVPER', '1');
INSERT INTO `gmcommands` VALUES ('PURGERAM', '4');
INSERT INTO `gmcommands` VALUES ('REFRESHMOBS', '2');
INSERT INTO `gmcommands` VALUES ('RELOADENCLOS', '3');
INSERT INTO `gmcommands` VALUES ('SAVE', '1');
INSERT INTO `gmcommands` VALUES ('SETADMIN', '4');
INSERT INTO `gmcommands` VALUES ('SETALIGN', '2');
INSERT INTO `gmcommands` VALUES ('SETINITQUESTION', '4');
INSERT INTO `gmcommands` VALUES ('SETMAXGROUP', '4');
INSERT INTO `gmcommands` VALUES ('SETREPONSES', '4');
INSERT INTO `gmcommands` VALUES ('SHOWFIGHTPOS', '4');
INSERT INTO `gmcommands` VALUES ('SHOWREPONSES', '4');
INSERT INTO `gmcommands` VALUES ('SHUTDOWN', '2');
INSERT INTO `gmcommands` VALUES ('SIZE', '2');
INSERT INTO `gmcommands` VALUES ('SPAWN', '2');
INSERT INTO `gmcommands` VALUES ('SPAWNSTARS', '2');
INSERT INTO `gmcommands` VALUES ('SPELLPOINT', '3');
INSERT INTO `gmcommands` VALUES ('SPWNFIX', '3');
INSERT INTO `gmcommands` VALUES ('TELEPORT', '1');
INSERT INTO `gmcommands` VALUES ('TITLE', '2');
INSERT INTO `gmcommands` VALUES ('TOOGLEAGGRO', '1');
INSERT INTO `gmcommands` VALUES ('UNBAN', '4');
INSERT INTO `gmcommands` VALUES ('UNBANIP', '4');
INSERT INTO `gmcommands` VALUES ('UNMUTE', '1');
INSERT INTO `gmcommands` VALUES ('UNMUTEMAP', '1');
INSERT INTO `gmcommands` VALUES ('VIEWSTUFF', '1');
INSERT INTO `gmcommands` VALUES ('WHO', '1');

DROP TABLE IF EXISTS `commands`;
CREATE TABLE `commands` (
  `id` int(11) NOT NULL DEFAULT '-1',
  `name` varchar(255) DEFAULT '',
  `functions` varchar(255) DEFAULT NULL,
  `conditions` varchar(255) DEFAULT NULL,
  `count` int(11) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=latin1;