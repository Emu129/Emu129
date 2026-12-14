-- PNJ et dialogues remis en accord avec le client : le client connaît le nom et les actions de chaque PNJ
-- ainsi que le texte des questions et des réponses. Les placements, les liens entre réponses et questions
-- et les étals ne sont pas dans le client : ils restent ceux de V5 et V11, sauf ce qui est retiré ici.

-- PNJ, questions et réponses absents du client : le client n'aurait aucun texte à afficher.
DELETE FROM npc_placements WHERE template_id IN (183, 1737, 2000, 3017);
DELETE FROM npc_sales WHERE npc_template_id IN (183, 1737, 2000, 3017);
DELETE FROM npc_templates WHERE id IN (183, 1737, 2000, 3017);
UPDATE npc_templates SET greeting_question_id = NULL WHERE greeting_question_id IN (11100, 20000, 50001, 50003, 50006, 50008, 78000);
DELETE FROM dialog_answer_effects WHERE next_question_id IN (11100, 20000, 50001, 50003, 50006, 50008, 78000);
DELETE FROM dialog_question_answers WHERE question_id IN (11100, 20000, 50001, 50003, 50006, 50008, 78000);
DELETE FROM dialog_question_parameters WHERE question_id IN (11100, 20000, 50001, 50003, 50006, 50008, 78000);
DELETE FROM dialog_question_answers WHERE answer_id IN (7, 11, 12, 13, 14, 16, 19, 21, 22, 27, 29, 30, 31, 33, 34, 35, 36, 37, 38, 39,
    46, 47, 48, 49, 50, 51, 60, 61, 62, 65, 66, 67, 68, 73, 75, 84, 85, 92, 98, 100,
    101, 107, 125, 129, 132, 137, 148, 150, 151, 156, 157, 159, 160, 161, 163, 170, 171, 174, 176, 178,
    180, 184, 185, 190, 201, 202, 204, 205, 206, 211, 212, 214, 222, 223, 261, 276, 277, 278, 312, 313,
    332, 335, 339, 367, 368, 379, 475, 476, 477, 567, 609, 656, 661, 663, 675, 676, 7714, 10014, 10015, 10016,
    10017, 10018, 10019, 20020, 20021, 50002, 50004, 50005, 50007, 50009, 50010, 50011, 78001, 78002, 78003);
DELETE FROM dialog_answer_effects WHERE answer_id IN (7, 11, 12, 13, 14, 16, 19, 21, 22, 27, 29, 30, 31, 33, 34, 35, 36, 37, 38, 39,
    46, 47, 48, 49, 50, 51, 60, 61, 62, 65, 66, 67, 68, 73, 75, 84, 85, 92, 98, 100,
    101, 107, 125, 129, 132, 137, 148, 150, 151, 156, 157, 159, 160, 161, 163, 170, 171, 174, 176, 178,
    180, 184, 185, 190, 201, 202, 204, 205, 206, 211, 212, 214, 222, 223, 261, 276, 277, 278, 312, 313,
    332, 335, 339, 367, 368, 379, 475, 476, 477, 567, 609, 656, 661, 663, 675, 676, 7714, 10014, 10015, 10016,
    10017, 10018, 10019, 20020, 20021, 50002, 50004, 50005, 50007, 50009, 50010, 50011, 78001, 78002, 78003);
DELETE FROM dialog_answer_rewards WHERE answer_id IN (7, 11, 12, 13, 14, 16, 19, 21, 22, 27, 29, 30, 31, 33, 34, 35, 36, 37, 38, 39,
    46, 47, 48, 49, 50, 51, 60, 61, 62, 65, 66, 67, 68, 73, 75, 84, 85, 92, 98, 100,
    101, 107, 125, 129, 132, 137, 148, 150, 151, 156, 157, 159, 160, 161, 163, 170, 171, 174, 176, 178,
    180, 184, 185, 190, 201, 202, 204, 205, 206, 211, 212, 214, 222, 223, 261, 276, 277, 278, 312, 313,
    332, 335, 339, 367, 368, 379, 475, 476, 477, 567, 609, 656, 661, 663, 675, 676, 7714, 10014, 10015, 10016,
    10017, 10018, 10019, 20020, 20021, 50002, 50004, 50005, 50007, 50009, 50010, 50011, 78001, 78002, 78003);
DELETE FROM dialog_answers WHERE id IN (7, 11, 12, 13, 14, 16, 19, 21, 22, 27, 29, 30, 31, 33, 34, 35, 36, 37, 38, 39,
    46, 47, 48, 49, 50, 51, 60, 61, 62, 65, 66, 67, 68, 73, 75, 84, 85, 92, 98, 100,
    101, 107, 125, 129, 132, 137, 148, 150, 151, 156, 157, 159, 160, 161, 163, 170, 171, 174, 176, 178,
    180, 184, 185, 190, 201, 202, 204, 205, 206, 211, 212, 214, 222, 223, 261, 276, 277, 278, 312, 313,
    332, 335, 339, 367, 368, 379, 475, 476, 477, 567, 609, 656, 661, 663, 675, 676, 7714, 10014, 10015, 10016,
    10017, 10018, 10019, 20020, 20021, 50002, 50004, 50005, 50007, 50009, 50010, 50011, 78001, 78002, 78003);
DELETE FROM dialog_questions WHERE id IN (11100, 20000, 50001, 50003, 50006, 50008, 78000);

-- Effets de réponse répétés à l'identique : un seul suffit.
DELETE FROM dialog_answer_effects WHERE answer_id = 79 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 80 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 109 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 110 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 111 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 112 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 113 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 118 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 121 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 122 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 124 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 126 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 127 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 128 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 130 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 131 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 133 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 134 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 135 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 138 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 141 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 143 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 144 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 145 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 158 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 168 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 198 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 203 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 209 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 216 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 259 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 271 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 272 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 279 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 280 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 297 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 305 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 317 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 319 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 320 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 322 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 329 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 333 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 334 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 337 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 338 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 340 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 341 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 342 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 343 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 345 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 358 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 365 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 384 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 464 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 465 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 466 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 478 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 479 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 482 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 484 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 485 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 510 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 543 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 559 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 560 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 564 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 571 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 572 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 573 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 574 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 575 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 576 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 605 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 605 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 658 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 677 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 678 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 679 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 681 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 682 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 732 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 797 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 805 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 818 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 907 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 987 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1003 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1004 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1006 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1010 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1014 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1016 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1017 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1239 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1246 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1250 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1269 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1284 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1307 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1309 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1310 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1311 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1312 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1313 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1314 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1315 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1317 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1318 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1319 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1320 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1321 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1322 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1323 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1324 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1325 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1327 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1328 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1330 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1332 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1367 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1415 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1422 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1424 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1426 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1509 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1559 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1575 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1581 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1600 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1610 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1612 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1647 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1648 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1655 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1657 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1658 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1662 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1718 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1903 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1904 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1907 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1936 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1937 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1948 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1952 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1953 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1954 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1971 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1972 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 1980 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2008 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2015 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2027 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2034 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2036 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2043 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2046 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2050 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2051 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2055 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2143 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2430 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2431 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2564 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2567 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2576 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2611 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2639 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2642 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2643 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2644 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2645 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2646 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2647 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2648 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2649 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2650 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2651 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2652 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2653 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2654 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2655 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2656 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2657 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2658 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2660 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2674 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2677 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2679 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2680 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2729 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2762 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 2762 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 2774 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2784 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2794 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2795 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2795 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 2801 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2802 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2825 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2840 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2842 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2847 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2852 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 2852 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 2874 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2876 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2877 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2926 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2944 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2950 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2957 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2960 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2962 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2963 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 2963 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 2980 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2983 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2984 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2990 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2992 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2993 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2994 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2995 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2998 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 2999 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3000 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3080 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3116 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3132 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3135 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3139 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3141 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3152 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3163 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3182 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3185 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3186 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3187 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3188 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3193 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3198 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3205 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3208 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3213 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3215 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3224 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3227 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3233 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3240 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3241 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3258 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3262 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3265 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3277 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3279 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3280 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3281 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3285 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3285 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3285 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3292 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3323 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3325 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3328 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3335 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3336 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3336 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3339 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3345 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3349 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3352 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3353 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3358 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3360 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3366 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3366 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3368 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3370 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3371 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3371 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3373 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3373 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3374 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3376 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3388 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3392 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3532 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3543 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3576 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3577 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3644 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3644 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3656 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3657 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3678 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3682 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3683 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3683 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3686 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 3686 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 3698 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3705 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3795 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3946 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 3947 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4544 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4580 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4598 AND position = 2;
DELETE FROM dialog_answer_effects WHERE answer_id = 4598 AND position = 3;
DELETE FROM dialog_answer_effects WHERE answer_id = 4739 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4741 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4743 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4745 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4748 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4749 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4752 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4754 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4755 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4758 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4759 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4762 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4763 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4765 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4768 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4774 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4777 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4778 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 4993 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5572 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5573 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5574 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5575 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5677 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5899 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 5919 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6018 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6020 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6022 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6500 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6501 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6509 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6510 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6511 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6518 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6524 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6530 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6575 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6584 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6628 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6697 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6760 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 6772 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7260 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7328 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7356 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7358 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7359 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7363 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7379 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7387 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7431 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7453 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7490 AND position = 1;
DELETE FROM dialog_answer_effects WHERE answer_id = 7491 AND position = 1;
UPDATE dialog_answer_effects SET position = 1 WHERE answer_id = 2795 AND position = 2;

-- Étals de PNJ à qui le client ne propose pas « Acheter/Vendre ».
DELETE FROM npc_sales WHERE npc_template_id IN (599);

-- Questions d'accueil : PNJ « Parler » sans accueil, dont une seule question jamais posée se présente sous leur nom.
INSERT INTO dialog_questions (id, text) VALUES
    (29, 'Bonjour, je suis Bowisse, le plus réputé des cordonniers... Et grand maître de l''Ordre du Cul Botté, spécialité martiale des cordonniers d''Amakna.'),
    (39, 'Bonjour, je suis Hanniboul Smisse, je suis le chef Forgeron d''une célèbre agence secrète, mais j''ai perdu de vue mes compatriotes depuis notre dernière opération secrète, essayez de les retrouver et prévenez-moi dès que possible.'),
    (87, 'Bonjour, je suis Charlotte, mais tout le monde ici m''appelle Charlot pour des raisons que j''ignore encore. Aidez-moi à comprendre pourquoi en me ramenant une preuve écrite et je saurai vous récompenser. 
Sinon, je recherche de la Farine de Blé pour faire quelques brioches, si vous me donnez une unité de Farine de Blé, je vous donnerai en échange une Ficelle en Lin.'),
    (258, 'Bonjour, je suis Aria Knofob. Je suis installée depuis peu dans la province d''Amakna, et pensais avoir été très chanceuse de trouver cette maison à vendre pour quelques kamas.
Il faut dire que le cadre est agréable, mais le bosquet qui l''entoure regorge d''Araknes. La lumière les attire, et je suis envahie. Ils se sont installés dans le grenier.'),
    (291, 'Bonjour, vous avez affaire à une légende, je suis Kwaker Vans. Cet imposteur de Kelog Korflex m''a pris ma place de leader sur le marché du pain en Amakna. Mais je prépare une contre-attaque, le Pain au curry sans curry !'),
    (362, 'Bonjour. Mon nom est Ronsha Nesto. Je suis veuve. En fait, je suis même quatre fois veuve. Tous mes maris ont été retrouvés morts, un Pic de Prespic planté dans le coeur. Les autorités n''ont jamais réussi à retrouver le Prespic à l''origine de ces horreurs.'),
    (367, 'Salut ! Je m''appelle Quincy Praïze. Je fabrique des oeufs-surprises avec mon père, Quin Praïze. On a besoin d''ingrédients, donc si tu veux bien nous aider tu pourras avoir une belle récompense.'),
    (370, 'Bonjour ! Je suis Otho Laringo, le forgeron. Je recherche un assistant pour m''aider dans la fabrication de mes armes. Tous ceux que j''ai eus se sont enfuis après une demi-journée de travail... Tsss, tous des froussards ! J''ai besoin des ressources nécessaires à la fabrication de mes armes. Je vous paierai, bien sûr.'),
    (394, 'Bonjour, je suis Ali Akelle, peintre illustrateur. Comme mes illustrations sont en noir et blanc, j''utilise des Pattes d''Arakne réduites en poudre pour faire ma peinture. D''ailleurs, j''en cherche, j''ai une commande urgente.'),
    (843, 'Les Bontariens sont vraiment trop calmes. Cela cache quelque chose. Un de nos espions a infiltré Bonta, il s''appelle Trojen Tihpor. Il doit être actuellement de garde autour des remparts dans la cité. Va le voir discrètement et rapporte-moi un rapport des activités bontariennes.'),
    (946, 'Salut, j''suis Allen Tokar, je t''offre une p''tite bière l''ami !  
Dis, tu n''aurais pas 4 kamas à m''avancer, je te les rends dès que je touche ma solde... En fait 8, ce serait mieux'),
    (3150, 'Bonjour #1 ! Je suis Liroye Merline la soeur de Fidji Merline, une des plus célèbres bricoleuses du continent. Nous sommes bricoleurs depuis plusieurs générations dans ma famille. Ma soeur et moi avons décidé de nous installer dans des cités rivales afin de faire profiter à tous de notre savoir et de notre expérience. Que veux-tu savoir ?'),
    (3160, 'Bonjour #1. Je suis Klako, un des meilleurs chasseurs de Dragodindes de la région. Mon ami Oshar Marif, le célèbre éleveur, est parti s''aventurer dans la caverne du Koulosse, mais n''est jamais revenu, si tu pouvais t''y rendre pour l''aider ou pour me ramener sa dépouille, je te serai reconnaissant. Mais seulement reconnaissant, ne t''attends pas à ce que je te fasse une ristourne sur mes filets pour autant !'),
    (5471, 'Bonjour, je suis Ernesto Rouste, célèbre mycologue et grand bastonneur à mes heures perdues. J''ai détourné l''art du Pandawushu, pour créer ma propre école martiale, basée sur la décapitation des Fungus. Et sans les mains s''il te plaît ! 
Bon, allons à l''essentiel. Que veux-tu savoir ? 
'),
    (6437, 'Salutations. Je m''appelle Gueurle et je suis à la tête d''une importante troupe de marchands. Lorsque je ne suis pas occupée par le monde des affaires, je m''occupe personnellement des hommes d''affaires et crois-moi, je m''y connais aussi bien en affaires qu''en hommes. Certains disent d''ailleurs de moi que je suis très dure en affaires, dans tous les sens du terme. Et toi, qu''en penses-tu ?');

UPDATE npc_templates SET greeting_question_id = 87 WHERE id = 23;
UPDATE npc_templates SET greeting_question_id = 102 WHERE id = 35;
UPDATE npc_templates SET greeting_question_id = 25 WHERE id = 51;
UPDATE npc_templates SET greeting_question_id = 29 WHERE id = 57;
UPDATE npc_templates SET greeting_question_id = 39 WHERE id = 58;
UPDATE npc_templates SET greeting_question_id = 258 WHERE id = 89;
UPDATE npc_templates SET greeting_question_id = 291 WHERE id = 94;
UPDATE npc_templates SET greeting_question_id = 362 WHERE id = 108;
UPDATE npc_templates SET greeting_question_id = 367 WHERE id = 110;
UPDATE npc_templates SET greeting_question_id = 370 WHERE id = 111;
UPDATE npc_templates SET greeting_question_id = 394 WHERE id = 122;
UPDATE npc_templates SET greeting_question_id = 946 WHERE id = 262;
UPDATE npc_templates SET greeting_question_id = 843 WHERE id = 364;
UPDATE npc_templates SET greeting_question_id = 3150 WHERE id = 765;
UPDATE npc_templates SET greeting_question_id = 3160 WHERE id = 771;
UPDATE npc_templates SET greeting_question_id = 5471 WHERE id = 1036;
UPDATE npc_templates SET greeting_question_id = 6437 WHERE id = 1113;
