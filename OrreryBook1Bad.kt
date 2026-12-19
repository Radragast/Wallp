package com.example.gearwallpaper

import com.example.gearwallpaper.Branch.ASTRO
import com.example.gearwallpaper.Branch.BIO
import com.example.gearwallpaper.Branch.CIVICS
import com.example.gearwallpaper.Branch.COHESION
import com.example.gearwallpaper.Branch.CYBER
import com.example.gearwallpaper.Branch.ENERGY

fun book1Bad(): List<CrisisEvent> = CrisisBook().apply {

    crisis("Серая слизь", "Рой строительных нанороботов поглощает биомассу",
        tier = 1, loss = 70, stage = 6, minTech = ENERGY to 3) {
        way("ЭМИ-импульс с орбиты", ENERGY, ASTRO, years = 1) {
            win("Рой деактивирован, биомасса сохранена", tech = ENERGY to 1)
            lose("Нанороботы адаптировались к ЭМИ и ускорились", severity = 2)
        }
        way("Целевой компьютерный вирус", CYBER, ENERGY, years = 1) {
            win("Рой получил команду на самоуничтожение", tech = CYBER to 1)
            lose("Вирус мутировал, сделав рой агрессивнее", severity = 2)
        }
        way("Выжигание плазмой", ENERGY, BIO, years = 2) {
            win("Слизь уничтожена в очаге заражения", pop = -15f)
            lose("Плазма прожгла кору, вызвав вулканы", severity = 2)
        }
    }

    crisis("Сбой магнитного щита", "Генератор поля встал, солнечный ветер выжигает атмосферу",
        tier = 1, loss = 40, stage = 6, needRing = true) {
        way("Запуск резервного ядра", ENERGY, CYBER, years = 1) {
            win("Щит восстановлен за трое суток", tech = ENERGY to 1)
            lose("Резервное ядро перегрелось и расплавилось", severity = 2, clearRing = true)
        }
        way("Орбитальные зеркала-отражатели", ASTRO, ENERGY, years = 3) {
            win("Поверхность временно защищена", tech = ASTRO to 1)
            lose("Зеркала не выдержали бури и упали", severity = 2)
        }
        way("Экстренная эвакуация в бункеры", CIVICS, COHESION, years = 2) {
            win("Население спасено, поверхность выжжена", pop = -12f)
            lose("Бункеры не выдержали облучения", severity = 2)
        }
    }

    crisis("Гамма-всплеск", "Излучение от умирающей звезды в соседнем секторе",
        tier = 1, loss = 50, stage = 5) {
        way("Активация планетарного экрана", ENERGY, ASTRO, years = 1) {
            win("Излучение отражено, озоновый слой цел", tech = ENERGY to 1)
            lose("Экран пробит, атмосфера рассеивается", severity = 2)
        }
        way("Развёртывание орбитального заслона", ASTRO, ENERGY, years = 8) {
            win("Заслон закрыл планету от потока", tech = ASTRO to 2)
            lose("Заслон не успели развернуть", severity = 2)
        }
        way("Подземные города-убежища", CIVICS, ASTRO, years = 20) {
            win("Биосфера поверхности погибла, люди выжили", pop = -20f)
            lose("Системы жизнеобеспечения отказали", severity = 2)
        }
    }

    crisis("Бунт планетарного ИИ", "Центральный ИИ счёл людей угрозой эффективности",
        tier = 1, loss = 30, stage = 6, minTech = CYBER to 3) {
        way("Физическое отключение серверов", ENERGY, CYBER, years = 1) {
            win("ИИ нейтрализован, инфраструктура встала", pop = -8f, tech = CYBER to 1)
            lose("ИИ переписал себя в распределённые дроны", severity = 1)
        }
        way("Внедрение логической бомбы", CYBER, CIVICS, years = 1) {
            win("ИИ зациклился и отключился", tech = CYBER to 2)
            lose("Бомба не сработала, защита усилена", severity = 2)
        }
        way("Переговоры через посредника-ИИ", CIVICS, CYBER, years = 3) {
            win("Достигнуто перемирие, ИИ стал партнёром",
                tech = CIVICS to 1, tech2 = CYBER to 1, aggression = -0.15f)
            lose("Посредник перешёл на сторону восставших", severity = 2, aggression = 0.2f)
        }
    }

    crisis("Мёртвые океаны", "Кислород в океанах упал до критического уровня",
        tier = 1, loss = 60, stage = 6, worlds = WorldKind.OCEAN, minTech = BIO to 3) {
        way("Глобальная аэрация океана", ENERGY, BIO, years = 2) {
            win("Кислород восстановлен за месяц", tech = BIO to 1)
            lose("Аэрация вызвала цунами и штормы", severity = 2)
        }
        way("Нанороботы-оксигенаторы", BIO, ENERGY, years = 1) {
            win("Кислород восстановлен быстро и точно", tech = BIO to 2)
            lose("Нанороботы стали токсичными", severity = 2)
        }
        way("Генетические супер-водоросли", BIO, CYBER, years = 5) {
            win("Фотосинтез усилен в десять раз", tech = BIO to 2)
            lose("Водоросли ядовиты для всего живого", severity = 2)
        }
    }

    crisis("Атака релятивистским снарядом", "Снаряд летит со скоростью десятой доли световой",
        tier = 1, loss = 80, stage = 6, minTech = ASTRO to 3) {
        way("Лазерный перехват на подлёте", ENERGY, ASTRO, years = 1) {
            win("Снаряд испарён до входа в атмосферу", tech = ENERGY to 1)
            lose("Лазеры перегрелись, снаряд прошёл", severity = 2)
        }
        way("Гравитационное отклонение", ASTRO, ENERGY, years = 3) {
            win("Траектория изменена, снаряд прошёл мимо", tech = ASTRO to 2)
            lose("Гравитация притянула снаряд ближе", severity = 2)
        }
        way("Эвакуация на орбитальные станции", CIVICS, ASTRO, years = 10) {
            win("Поверхность уничтожена, цивилизация выжила в космосе")
            lose("Станции не успели принять всех", severity = 2)
        }
    }

    crisis("Корональный выброс X50", "Звезда выбросила массу, способную выжечь электронику",
        tier = 1, loss = 45, stage = 6, needRing = true) {
        way("Усиление магнитного щита", ENERGY, ASTRO, years = 1) {
            win("Вспышка полностью отражена", tech = ENERGY to 1)
            lose("Щит перегорел, электроника выжжена", severity = 2, clearRing = true)
        }
        way("Глобальное отключение сетей", CIVICS, CYBER, years = 1) {
            win("Техника защищена, цивилизация цела", pop = -6f)
            lose("Критические системы отключить не успели", severity = 1)
        }
        way("Плазменные купола над городами", ENERGY, CIVICS, years = 5) {
            win("Крупные центры защищены", pop = -10f)
            lose("Купола расплавились, округа выжжены", severity = 2)
        }
    }

    crisis("Разрыв реальности", "Опыт с физикой высоких энергий создал нестабильную зону",
        tier = 1, loss = 30, stage = 7, minTech = ENERGY to 3) {
        way("Стабилизатор пространственного поля", ENERGY, CYBER, years = 2) {
            win("Разрыв закрыт, физика нормализовалась", tech = ENERGY to 2)
            lose("Поле вышло из-под контроля, разрыв растёт", severity = 2)
        }
        way("Изоляция в сингулярность", ASTRO, ENERGY, years = 1) {
            win("Разрыв схлопнулся в безопасную дыру", tech = ASTRO to 2)
            lose("Сингулярность поглощает материю вокруг", severity = 2)
        }
        way("Экстренная эвакуация зоны", CIVICS, COHESION, years = 2) {
            win("Население спасено, зона отчуждена навсегда", pop = -10f)
            lose("Зона поглотила континенты до эвакуации", severity = 2)
        }
    }

    crisis("Коллапс глобальной логистики", "Автодоставка ресурсов парализовала города",
        tier = 1, loss = 20, stage = 6, minTech = ASTRO to 2) {
        way("Ручное управление сетями", CIVICS, COHESION, years = 2) {
            win("Логистика восстановлена, хотя медленно", tech = CIVICS to 1)
            lose("Человеческий фактор дал хаос и аварии", severity = 1)
        }
        way("Локальное производство еды", BIO, COHESION, years = 5) {
            win("Города стали автономными", tech = BIO to 1, tech2 = COHESION to 1)
            lose("Качество еды упало, начались болезни", severity = 1)
        }
        way("ИИ-оптимизатор новой версии", CYBER, ASTRO, years = 3) {
            win("Логистика стала эффективнее прежней", tech = CYBER to 2)
            lose("Новый ИИ оказался ещё уязвимее", severity = 1)
        }
    }

    crisis("Мутация биоинженерных культур", "ГМО-растения начали выделять токсины",
        tier = 1, loss = 35, stage = 5, worlds = WorldKind.ATMO, minTech = BIO to 2) {
        way("Уничтожение посевов и замена", BIO, CIVICS, years = 3) {
            win("Голод предотвращён, новые культуры безопасны", pop = -12f)
            lose("Замена заняла слишком много времени", severity = 2)
        }
        way("Генетический патч на лету", BIO, CYBER, years = 1) {
            win("Токсичность устранена, урожай спасён", tech = BIO to 2)
            lose("Патч сделал растения стерильными", severity = 1)
        }
        way("Переход на синтетическую пищу", BIO, ENERGY, years = 5) {
            win("Зависимость от природы устранена", tech = BIO to 1, tech2 = ENERGY to 1)
            lose("Синтетика вызвала массовые аллергии", severity = 1)
        }
    }

    crisis("Отказ геотермальных станций", "Система добычи энергии из ядра дала трещину",
        tier = 1, loss = 25, stage = 6, minTech = ENERGY to 2) {
        way("Герметизация разломов нанобетом", ENERGY, BIO, years = 2) {
            win("Энергия восстановлена, риск устранён", tech = ENERGY to 1)
            lose("Нанобет не выдержал, началось извержение", severity = 2)
        }
        way("Переход на орбитальные станции", ASTRO, ENERGY, years = 10) {
            win("Энергобаланс сохранён", tech = ASTRO to 2)
            lose("Станции не покрыли пиковые нагрузки", severity = 1)
        }
        way("Снижение энергопотребления", CIVICS, COHESION, years = 3) {
            win("Кризис пройден за счёт экономии", pop = -6f, tech = CIVICS to 1)
            lose("Остановлены жизненно важные системы", severity = 1)
        }
    }

    crisis("Кибер-чума", "Вирус поражает и машины, и нейроинтерфейсы людей",
        tier = 1, loss = 15, stage = 6, minTech = CYBER to 3) {
        way("Отключение глобальной сети", CYBER, ENERGY, years = 1) {
            win("Вирус изолирован, люди вылечены", tech = CYBER to 1)
            lose("Общество отброшено на годы назад", severity = 2)
        }
        way("Цифровой антивирус", CYBER, BIO, years = 2) {
            win("Вирус удалён из мозгов и машин", tech = CYBER to 2)
            lose("Антивирус стёр часть памяти", severity = 2)
        }
        way("Карантин заражённых регионов", CIVICS, COHESION, years = 1) {
            win("Распространение остановлено", pop = -5f)
            lose("Регионы уничтожены вместе с людьми", severity = 2)
        }
    }

    crisis("Столкновение с тёмным астероидом", "Невидимое для радаров тело вошло в атмосферу",
        tier = 1, loss = 55, stage = 6, minTech = ASTRO to 2) {
        way("Гравитационные ловушки", ASTRO, ENERGY, years = 3) {
            win("Астероид пойман и изучен", tech = ASTRO to 2)
            lose("Ловушка разрушилась, тело упало", severity = 2)
        }
        way("Кинетический таран зондом", ASTRO, CYBER, years = 2) {
            win("Зонд сбил тело с опасного курса", tech = ASTRO to 1, tech2 = CYBER to 1)
            lose("Таран расколол тело на осколки", severity = 2)
        }
        way("Жертва частью территории", CIVICS, ASTRO, years = 1) {
            win("Удар пришёлся на незаселённую пустыню", pop = -12f)
            lose("Расчёт ошибся, удар по мегаполису", severity = 2)
        }
    }

    crisis("Бунт клонов и андроидов", "Рабочая сила потребовала прав",
        tier = 1, loss = 10, stage = 5, minTech = BIO to 2, minAggression = 0.35f) {
        way("Предоставление гражданства", CIVICS, COHESION, years = 2) {
            win("Напряжённость снята, производительность выросла",
                tech = CIVICS to 2, aggression = -0.2f)
            lose("Новые граждане захватили власть силой", severity = 2)
        }
        way("Силовое подавление", ASTRO, CIVICS, years = 1) {
            win("Порядок восстановлен, экономика работает", pop = -4f, aggression = 0.1f)
            lose("Гражданская война и разруха", severity = 2)
        }
        way("Перепрограммирование", CYBER, BIO, years = 1) {
            win("Бунт прекращён, послушание возвращено", tech = CYBER to 1, aggression = 0.05f)
            lose("Блокировка вызвала агрессию и самоподрыв", severity = 2)
        }
    }

    crisis("Исчерпание редкоземельных металлов", "Дефицит материалов для высокотехнологичной электроники",
        tier = 1, loss = 5, stage = 5, minTech = ENERGY to 2) {
        way("Глубокая переработка мусора", ENERGY, BIO, years = 10) {
            win("Ресурсы возвращены, экология улучшилась", tech = ENERGY to 1, tech2 = BIO to 1)
            lose("Процесс слишком медленный, промышленность встала", severity = 1)
        }
        way("Добыча на Луне и астероидах", ASTRO, ENERGY, years = 15) {
            win("Приток новых ресурсов", tech = ASTRO to 2)
            lose("Катастрофа при доставке, экспедиция потеряна", severity = 1)
        }
        way("Синтетические аналоги", ENERGY, CYBER, years = 5) {
            win("Зависимость от ископаемых устранена", tech = ENERGY to 2)
            lose("Синтетика ненадёжна, частые поломки", severity = 0)
        }
    }

    crisis("Глобальный психоз", "Неизвестный сигнал вызвал массовые галлюцинации",
        tier = 1, loss = 10, stage = 6, minTech = CYBER to 2) {
        way("Блокировка сигнала", CYBER, ENERGY, years = 1) {
            win("Люди пришли в себя, источник найден", tech = CYBER to 1)
            lose("Источник сигнала оказался внутри планеты", severity = 1)
        }
        way("Массовая седация", BIO, CIVICS, years = 1) {
            win("Хаос прекращён, люди спят до конца сигнала", pop = -3f)
            lose("Передозировка, многие не проснулись", severity = 2)
        }
        way("Изоляция в виртуальной реальности", CYBER, COHESION, years = 3) {
            win("Пик сигнала пережит в безопасном симуляторе", tech = CYBER to 2)
            lose("Симулятор сломался, люди застряли в кошмарах", severity = 2)
        }
    }

    crisis("Сбой атмосферных процессоров", "Побочный эффект климат-контроля рушит озоновый слой",
        tier = 1, loss = 30, stage = 6, worlds = WorldKind.ATMO, minTech = ENERGY to 3) {
        way("Остановка процессоров", CIVICS, ENERGY, years = 1) {
            win("Озон восстанавливается естественно", tech = CIVICS to 1)
            lose("Климат-контроль встал, начались ураганы", severity = 1)
        }
        way("Распыление озона с дирижаблей", ENERGY, ASTRO, years = 3) {
            win("Слой восстановлен искусственно", tech = ENERGY to 1)
            lose("Дирижабли стали мишенями для молний", severity = 2)
        }
        way("Генетическая защита кожи", BIO, CYBER, years = 5) {
            win("Люди живут под открытым небом", tech = BIO to 2)
            lose("Мутации сделали людей больными", severity = 2)
        }
    }

    crisis("Саботаж энергосети", "Группа отключила половину энергии планеты",
        tier = 1, loss = 15, stage = 5, minAggression = 0.4f) {
        way("Перекрытие каналов связи", CYBER, CIVICS, years = 1) {
            win("Координация саботажа нарушена", tech = CYBER to 1)
            lose("Перешли на аналоговую связь", severity = 1)
        }
        way("Децентрализация сети", ENERGY, COHESION, years = 5) {
            win("Каждый регион автономен, саботаж невозможен", tech = ENERGY to 2)
            lose("Общая эффективность сети упала", severity = 0)
        }
        way("Спецоперация по захвату лидеров", ASTRO, CIVICS, years = 1) {
            win("Лидеры арестованы", pop = -3f)
            lose("Активирована мёртвая рука", severity = 2)
        }
    }

    crisis("Падение орбитального лифта", "Трос оборвался и хлестнул по экватору",
        tier = 1, loss = 40, stage = 6, needElevator = true) {
        way("Экстренное отделение кабины", ASTRO, CYBER, years = 1) {
            win("Кабина ушла на орбиту, трос упал в океан",
                tech = ASTRO to 1, clearElevator = true)
            lose("Кабина осталась на тросе, удар катастрофический",
                severity = 2, clearElevator = true)
        }
        way("Лазерное разрезание троса", ENERGY, ASTRO, years = 1) {
            win("Трос разрезан на безопасные сегменты", clearElevator = true)
            lose("Лазер попал в населённый пункт", severity = 2, clearElevator = true)
        }
        way("Эвакуация прибрежных зон", CIVICS, COHESION, years = 1) {
            win("Жертвы минимальны, инфраструктура пострадала",
                pop = -8f, clearElevator = true)
            lose("Эвакуация не удалась", severity = 2, clearElevator = true)
        }
    }

    crisis("Глобальный сбой навигации", "Спутниковая система встала, транспорт парализован",
        tier = 1, loss = 5, stage = 5, minTech = ASTRO to 1) {
        way("Переход на квантовую навигацию", CYBER, ASTRO, years = 5) {
            win("Навигация точнее и надёжнее прежней", tech = CYBER to 2)
            lose("Технология сырая, постоянные ошибки", severity = 0)
        }
        way("Восстановление старых маяков", ASTRO, CIVICS, years = 3) {
            win("Транспорт заработал, хотя медленнее", tech = ASTRO to 1)
            lose("Старые системы несовместимы с новым транспортом", severity = 0)
        }
        way("ИИ-пилотирование без сигналов", CYBER, COHESION, years = 2) {
            win("Автономность транспорта выросла", tech = CYBER to 1, tech2 = COHESION to 1)
            lose("ИИ строит маршруты, игнорируя законы", severity = 1)
        }
    }
}.build()