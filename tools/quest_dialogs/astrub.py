"""Quêtes d'Astrub. Les enchaînements suivent les textes du client, dont les numéros se suivent."""
from .script import (by_dialog, come_back, discover, drop, place, quest, reply, say, say_only, show, step_gives, talk,
                     visit)

THANKS, WORKER_THANKS = 1952, 2119

# 26 « Manuscrit de Terra Cogita »
talk(447, 26, offer=1838, steps={74: 1839, 80: 1839, 81: 1839, 163: 1839, 164: 1839, 211: 1839}, finished=2829)
say_only(1838, 1609)
reply(1609, 1839)
say_only(1839, 1600, 1601)
reply(1600, start=26)
come_back(447, 330, 331, 332, 334, 336, 447)

# 9 « Grain de folie à Astrub »
talk(448, 9, offer=1840, steps={23: 2069, 27: 2122}, done=2121, finished=2121)

# 3 « La discorde végétale »
talk(449, 3, offer=1841, steps={2: 1881, 3: 1882, 4: 1883, 5: 1884, 32: 2337}, done=WORKER_THANKS,
     finished=WORKER_THANKS)
place(488, 951)
talk(488, 3, visit={5: 2054}, steps={5: 2054}, finished=2054)
say_only(1841, 1637, 1636)
reply(1637, 1881, start=3)
reply(1684, 2211)
say_only(1884, 1684)
say_only(2337, 1788)
reply(1788, complete=(148, 315), fight=[(482, 3)])
SOUTH_ASTRUB = (7383, 7384, 7399, 7400, 7415, 7431, 7447)
discover(2, *SOUTH_ASTRUB)
discover(32, *SOUTH_ASTRUB)

# 4 « La complainte du chacha »
talk(457, 4, offer=1843, steps={6: 1843, 7: 1845, 8: 1847, 9: 1849}, finished=1851)
say_only(1843, 1724)
say_only(1845, 1606, 1844, 1845, 1846, 1847)
for answer, food in ((1606, 1782), (1844, 1783), (1845, 598), (1846, 1781), (1847, 367)):
    reply(answer, 1847, complete=(35,), take=[(food, 1)])
say_only(1847, 1608)
say_only(1849, 1781)
reply(1781, 1851, complete=(39,), take=[(6770, 1)])
drop(480, 6770, 4)
discover(36, 7396)
discover(37, 7555)
discover(38, 7349, 7501)
discover(40, 7462)
come_back(457, 41)

# 5 « De la difficulté à être Bijoutier »
talk(462, 5, steps={10: 1922, 11: 2109, 12: 1926, 13: 1929})
for question in (1922, 2109, 1926, 1929):
    say(question, 2008)

# 10 « Problème de livraison »
CAKE, BLANK_FORM, SIGNED_FORM = 6788, 6790, 6787
talk(463, 10, visit={28: 1907, 29: 1913, 30: 2118}, steps={26: 1906, 28: 1908, 29: 1914, 30: 2125}, done=2126)
say_only(1905, 1641)
reply(1641, 1906, start=10, give=[(CAKE, 4)], unless=CAKE)
say_only(1907, 1653)
reply(1653, 1908)
say_only(1913, 1857)
reply(1857, 1914)
say_only(1914, 1650)
reply(1650, give=[(BLANK_FORM, 1)], unless=BLANK_FORM)
say_only(2118, 1860)
reply(1860, 2125)
say_only(2125, 1894)
reply(1894, give=[(CAKE, 1)], unless=CAKE)
for npc, question in ((464, 2228), (467, 2229), (482, 2231), (453, 2235)):
    talk(npc, 10, visit={26: question})
talk(454, 10, visit={28: 1911}, steps={28: 1911})
say_only(1911, 1652)
reply(1652, 1912)
talk(477, 10, visit={30: 2127}, steps={30: 2128})
talk(494, 10, carrying={(29, BLANK_FORM): 2112})
say_only(2112, 1792)
reply(1792, take=[(BLANK_FORM, 1)], give=[(SIGNED_FORM, 1)])
visit(454, 59)
come_back(463, 63, 62, 267, 64)

# 11 « Pleur Nycheuz »
talk(451, 11, offer=1910, steps={31: 2239, 33: 2212, 103: 2213}, done=THANKS, finished=THANKS)
discover(192, 7386)
discover(198, 7380, 7381, 7382, 7397, 7398, 7412, 7413, 7414)
come_back(451, 316)

# 13 « Un ours dans la bouftonerie »
talk(468, 13, offer=1895, steps={34: 2289, 35: 2289, 36: 1899, 37: 2340}, done=WORKER_THANKS, finished=WORKER_THANKS)
talk(497, 13, visit={35: 2290, 37: 2339}, steps={35: 2290, 36: 2129, 37: 2129})
visit(497, 65)
drop(453, 6862, 13)
discover(67, 7323)

# 14 « La dernière mode »
talk(467, 14, visit={53: 1859, 54: 2135}, steps={52: 2133, 53: 2134, 54: 1862}, done=1863)
say_only(1859, 1615)
reply(1615, 2134)
say_only(2135, 1616)
reply(1616, 1862)
for question in (2133, 2134, 1862, 1863):
    say(question, 1129)

# 24 « Vol...Age ? »
talk(454, 24, offer=1885, visit={71: 1894}, steps={70: 1887, 71: 1896, 72: 1898, 150: 1901}, done=1901, finished=1901)
say_only(1894, 1643)
reply(1643, 1896)
say_only(1898, 1824)
reply(1824, fight=[(470, 3)])
talk(455, 24, visit={70: 1889}, steps={70: 1890})
say_only(1889, 1640)
reply(1640, 1890)
discover(127, 7328, 7344, 7360, 7376, 7392, 7408, 7424, 7440, 7456)
discover(128, 7599, 7603)
discover(129, 7337, 7353, 7369, 7385, 7401, 7417, 7433, 7449)
discover(132, 7599, 7603)

# 36 « Bière en danger »
say(1930, 1663)
reply(1663, 1947)
say_only(1947, 1664)
reply(1664, 1948)
say_only(1948, 1665)
reply(1665, start=36)
talk(464, 36, visit={88: 1955}, steps={87: 1948, 88: 1956}, done=WORKER_THANKS)
say_only(1955, 1784)
reply(1784, 1956)
talk(490, 36, visit={87: 1953}, steps={87: 1954})
say_only(1953, 1667)
reply(1667, 1954)
come_back(464, 164, 167)
talk(476, 36, steps={88: 1961})
say_only(1961, 1675, 1674)
reply(1675, 1964)
reply(1674, 1965)
say_only(1964, 1677, 1666)
reply(1677, 1966, kamas=2500)
reply(1666)
say_only(1966, 1681)
reply(1681, 1969)
say_only(1969, 1683)
reply(1683, 1970)
say_only(1970, 1686)
reply(1686, 1973, complete=(165,))

# 43 « Chasse à l'écureuil »
talk(524, 43, offer=2245, steps={131: 2245}, finished=2295)
say_only(2245, 1878)
reply(1878, start=43, fight=[(469, 2), (469, 3), (469, 4)])

# 44 « Ne pas vendre la mèche avant de l'avoir tuée »
talk(470, 44, offer=2265, visit={134: 2269}, steps={133: 2266, 145: 2266, 134: 2263}, done=2264, finished=2264)
say_only(2269, 1785)
reply(1785, 2263)
say_only(2263, 1897)
# Les onze mèches n'existent pas en jeu : toutes les touffes de cheveux que portent les monstres font l'affaire.
reply(1897, 2264, complete=(263,), take=[(2350, 11)])
# Boulanger sombre, mineur sombre, forgeron sombre, bandit roublard, Fourbasse, Pandit et vampire
for hairy in (153, 118, 119, 155, 217, 517, 127):
    drop(hairy, 2350, 44)
talk(482, 44, visit={133: 2344, 145: 2345}, steps={133: 2344, 145: 2345})
step_gives(133, (6859, 1))

# 45 « A la recherche des Enus disparus »
quest(45, 'A la recherche des Enus disparus',
      (135, 'Un début de piste', 4000, 0, [(264, 4, None, None, None, None)]),
      (146, 'Un tien vaut mieux que 2 pods de rat', 8000, 0,
       [(305, 6, None, None, 465, 1), (306, 1, 506, None, None, None), (309, 9, 505, None, None, None)]))
discover(264, 7571)
talk(505, 45, offer=2214, visit={135: 2389, 146: 2389}, steps={135: 2214, 146: 2389}, done=2338, finished=2338)
say_only(2214, 1858)
reply(1858, start=45)
talk(506, 45, steps={146: 2215}, visit={146: 2216}, finished=2354)
say_only(2215, 1940)
reply(1940, fight=[(465, 3)])
say_only(2216, 1859)
reply(1859, 2217)
say_only(2217, 1959)
reply(1959, 2353)
say_only(2353, 1960)
reply(1960, 2354)
say_only(2354, 2106)

# 47 à 52 : les commandes d'Ant Emicheun
ANT = ((47, 139, 2312, 2318, 2341), (48, 140, 2313, 2319, 2110), (49, 141, 2322, 2322, 2110),
       (50, 142, 2316, 2323, 2341), (51, 143, 2324, 2324, 2110), (52, 144, 2314, 2325, 2110))
for number, step, offer, reminder, thanks in ANT:
    talk(543, number, offer=offer, after=number - 1 if number > 47 else None, steps={step: reminder}, done=thanks)
say_only(2312, 1926)
reply(1926, 2318, start=47)
say_only(2313, 1942)
reply(1942, 2319, start=48)
say_only(2322, 1943)
reply(1943, start=49)
say_only(2316, 1934)
reply(1934, 2323, start=50)
say_only(2324, 1923)
reply(1923, start=51)
say_only(2314, 1930)
reply(1930, 2325, start=52)

# 53 « Pauvre Kwikwi »
talk(477, 53, offer=1852, steps={147: 1854, 148: 1855}, done=1855, finished=1855)

# ------------------------------------------------------------------ initiations de classe
# 8 Sacrieur « Du sang froid ! »
talk(472, 8, offer=2021, breed=11, steps={21: 2033, 25: 2153, 41: 2045}, done=2032, finished=2032)
say_only(2021, 1710, 1712)
reply(1710, 2022)
reply(1712, 2027)
say_only(2022, 1791, 1789)
reply(1791, 2024)
reply(1789, 2026)
say_only(2024, 1713)
reply(1713, 2033, start=8, complete=(48, 72))
say_only(2033, 1826)
reply(1826, 2035)
say_only(2035, 1831)
reply(1831, complete=(204,))
talk(486, 8, visit={25: 2041, 41: 2050}, steps={25: 2041, 41: 2159})
say_only(2041, 1717)
reply(1717, 2042, complete=(118,))
say_only(2042, 1723)
reply(1723, give=[(6815, 1)], unless=6815)
by_dialog(118)
talk(465, 8, carrying={(25, 6815): 2327})
say_only(2327, 1931)
reply(1931, fight=[(458, 2)])
talk(481, 8, visit={41: 2062}, steps={41: 2062})

# 15 Enutrof « Une taupe de trop dans mon Astrub »
talk(481, 15, offer=1937, breed=3, steps={45: 2174, 49: 2139, 51: 2138}, done=1935, finished=1935)
say_only(1937, 1671)
reply(1671, start=15)
talk(489, 15, visit={49: 1939}, steps={49: 2136, 51: 2138})
talk(474, 15, visit={49: 1991, 51: 1991}, steps={49: 2142, 51: 2142})
talk(493, 15, visit={49: 2011, 51: 2011}, steps={49: 2137, 51: 2138})

# 16 Eniripsa « Et une baguette de Dzibi, une ! »
talk(479, 16, offer=1941, breed=7, steps={44: 1985, 46: 2301, 47: 1986}, visit={47: 1942}, done=1942, finished=1942)
say_only(1941, 1805)
reply(1805, 1985, start=16)
talk(492, 16, visit={46: 1997, 47: 2003}, steps={46: 2006, 47: 2144}, done=2003)
talk(486, 16, visit={47: 1999}, steps={46: 2005})
step_gives(46, (6803, 2))

# 20 Iop « Epée : mode d'emploi »
talk(494, 20, offer=2028, breed=8, visit={76: 2167}, steps={67: 2040, 68: 2040, 69: 2060, 76: 2169}, done=2170,
     finished=1920 and 2310)
say_only(2028, 1726)
reply(1726, 2029)
say_only(2029, 1728)
reply(1728, start=20)
talk(482, 20, visit={68: 2037, 69: 2034}, steps={68: 2043})
talk(484, 20, visit={68: 2036}, steps={68: 2036})

# 21 Ecaflip « Forgée sur un pari »
talk(495, 21, offer=2046, breed=6, steps={61: 2051, 62: 2052, 63: 2060}, done=2061, finished=2061)
say_only(2046, 1810)
reply(1810, 2047)
say_only(2047, 1811)
reply(1811, 2048)
say_only(2048, 1813)
reply(1813, 2049)
say_only(2049, 1933)
reply(1933, start=21, give=[(6833, 2)], unless=6833)
talk(482, 21, visit={61: 2053, 62: 2053, 63: 2058})
talk(486, 21, visit={61: 2055, 62: 2055, 63: 2056})
step_gives(61, (6836, 1), (6835, 1))
step_gives(62, (6838, 1), (6837, 1))

# 25 Crâ « Savoir de Crâ »
talk(480, 25, offer=2063, breed=9, visit={78: 2076}, steps={73: 2068, 75: 2078, 78: 2320}, finished=2246)
say_only(2063, 1742)
reply(1742, 2066)
say_only(2066, 1743)
reply(1743, 2068, start=25, complete=(134, 155))
talk(483, 25, steps={73: 2083, 75: 2204, 78: 2008}, visit={75: 2234, 78: 2303}, done=2186, finished=2303)
say_only(2083, 1888)
reply(1888, fight=[(472, 2)])
talk(484, 25, visit={75: 2017}, steps={75: 2017})
say(2017, 1852)
reply(1852, give=[(6853, 1)], unless=6853)
talk(471, 25, visit={75: 2201}, steps={75: 2201})
say_only(2201, 1843)
reply(1843, 2202, give=[(384, 1)], unless=384)
talk(503, 25, visit={75: 2193}, steps={75: 2191})
say_only(2193, 1867)
reply(1867, give=[(88, 1)], unless=88)
visit(503, 182)
talk(486, 25, visit={78: 2227}, steps={78: 2226})
show(143)
come_back(483, 144)

# 37 Xélor « Futuramakna »
talk(473, 37, offer=2012, breed=5, visit={91: 2018}, steps={90: 2195, 91: 2197, 92: 2198}, done=2198, finished=2199)
say_only(2012, 1705)
reply(1705, 2200)
say_only(2200, 1735)
reply(1735, 2195, start=37)
say_only(2018, 1836)
talk(486, 37, visit={90: 2015})
talk(487, 37, visit={90: 2016})
talk(484, 37, visit={90: 2017})

# 38 Osamodas « Les Enutrofs sont nos amis, il faut... »
talk(497, 38, offer=2221, breed=2, steps={93: 2220, 94: 2222}, done=2089, finished=2244)
say_only(2221, 1645)
reply(1645, 2081)
say_only(2081, 1738)
reply(1738, 2082, start=38)
talk(479, 38, visit={94: 2084}, steps={94: 2084})
talk(485, 38, visit={94: 2085}, steps={94: 2223})
come_back(497, 185)

# 39 Sadida « Initiation à la nature... des Sadidas. »
talk(496, 39, offer=2064, breed=10, visit={104: 2067}, steps={102: 2238, 104: 2243}, finished=2071)
say_only(2064, 1755)
reply(1755, 2205)
say_only(2205, 1748)
reply(1748, start=39)
talk(484, 39, visit={102: 2072, 104: 2072}, steps={102: 2207})
talk(485, 39, visit={102: 2077, 104: 2077}, steps={104: 2240})
talk(492, 39, visit={104: 2070}, steps={104: 2070}, done=2209, finished=2209)

# 42 Féca « Fecaffe à mon troupeau »
talk(471, 42, offer=1909, breed=1, visit={127: 1951, 132: 1960}, steps={118: 1945, 127: 2251, 132: 2257}, done=2257,
     finished=2257)
say_only(1909, 1715)
reply(1715, 1916)
say_only(1916, 1718, 1719)
reply(1718, 1945, start=42, complete=(217,), earn=10)
reply(1719)
for bouftou in range(529, 534):
    talk(bouftou, 42, visit={118: 2294, 127: 2294})
talk(472, 42, visit={127: 2249}, steps={127: 2250})
say_only(2249, 1890)
reply(1890, 2250)
say_only(2250, 1882)
reply(1882, give=[(2041, 4)], unless=2041)
discover(253, 7573)
discover(256, 7529)
