package com.example.gearwallpaper

import com.example.gearwallpaper.Branch.ASTRO
import com.example.gearwallpaper.Branch.BIO
import com.example.gearwallpaper.Branch.CIVICS
import com.example.gearwallpaper.Branch.COHESION
import com.example.gearwallpaper.Branch.CYBER
import com.example.gearwallpaper.Branch.ENERGY

fun book0Good(): List<CrisisEvent> = CrisisBook().apply {

    boon("Научный прорыв", "Открыта новая физика, меняющая понимание мира",
        tier = 0, success = 50, stage = 3) {
        way("Глобальное исследование", CYBER, ENERGY, years = 5) {
            win("Все ветки продвинулись на уровень", allTech = 1)
            lose("Учёные поссорились, застой в науке", severity = 0)
        }
        way("Секретная лаборатория", CYBER, BIO, years = 3) {
            win("Профильная ветка выросла на два уровня", tech = CYBER to 2)
            lose("Прототип взорвался, данные утеряны", pop = -6f, severity = 1)
        }
        way("Открытая публикация", CYBER, CIVICS, years = 2) {
            win("Знания разошлись по миру", allTech = 1, aggression = 0.1f)
            lose("Прорыв использован против нас", pop = -8f, severity = 1)
        }
    }

    boon("Медицинское открытие", "Найдено лечение, продолжительность жизни выросла",
        tier = 0, success = 60, stage = 3) {
        way("Бесплатная вакцинация", BIO, CIVICS, years = 2) {
            win("Население выросло, медицина шагнула вперёд", pop = 20f, tech = BIO to 1)
            lose("Вакцина вызвала побочные эффекты", pop = -6f, severity = 1)
        }
        way("Платное лечение", BIO, ENERGY, years = 2) {
            win("Медицина рванула вперёд, казна полна", tech = BIO to 2)
            lose("Выжили только богатые, бунты", pop = -5f, severity = 1, aggression = 0.15f)
        }
        way("Открытый исходник", BIO, CYBER, years = 1) {
            win("Все вылечены быстро", pop = 10f, tech = BIO to 1)
            lose("Компании саботировали производство", severity = 0)
        }
    }

    boon("Объединение наций", "Создано эффективное мировое правительство",
        tier = 0, success = 40, stage = 4) {
        way("Мирный договор", CIVICS, COHESION, years = 3) {
            win("Конфликты забыты", tech = COHESION to 1, aggression = -0.2f)
            lose("Договор нарушен через год", severity = 0, aggression = 0.1f)
        }
        way("Силовое объединение", ASTRO, CIVICS, years = 2) {
            win("Единый закон, порядок", tech = COHESION to 2, aggression = -0.1f)
            lose("Гражданская война против диктатуры", pop = -15f, severity = 2)
        }
        way("Федерация", CIVICS, CYBER, years = 4) {
            win("Союз самостоятельных регионов", tech = CIVICS to 1, tech2 = CYBER to 1,
                aggression = -0.15f)
            lose("Федерация распалась на враждующие части", severity = 1, aggression = 0.2f)
        }
    }

    boon("Открытие ресурсов", "Найдены гигантские залежи лития и урана",
        tier = 0, success = 55, stage = 3) {
        way("Государственная добыча", ENERGY, CIVICS, years = 3) {
            win("Бюджет полон, энергетика растёт", pop = 5f, tech = ENERGY to 1)
            lose("Коррупция съела всю прибыль", severity = 0)
        }
        way("Частные компании", ENERGY, ASTRO, years = 2) {
            win("Быстрый старт добычи", tech = ENERGY to 2)
            lose("Монополия взвинтила цены", pop = -4f, severity = 1)
        }
        way("Открытая лицензия", ENERGY, COHESION, years = 3) {
            win("Доступ есть у всех", pop = 8f, tech = ENERGY to 1)
            lose("Ресурсы разворованы", severity = 0)
        }
    }

    boon("Урожайный год", "Климатическая аномалия подняла урожай зерна",
        tier = 0, success = 65, stage = 2, worlds = WorldKind.ATMO) {
        way("Экспорт зерна", CIVICS, COHESION, years = 1) {
            win("Население и казна выросли", pop = 15f)
            lose("Цены упали, фермеры банкроты", severity = 0)
        }
        way("Запасы на будущее", COHESION, CIVICS, years = 1) {
            win("Создана защита от голода", pop = 10f)
            lose("Запасы сгнили в амбарах", severity = 0)
        }
        way("Помощь голодающим", CIVICS, BIO, years = 1) {
            win("Голод отступил, общество сплотилось", pop = 10f, tech = COHESION to 1,
                aggression = -0.05f)
            lose("Логистика не сработала", severity = 0)
        }
    }

    boon("Дипломатический успех", "Подписан долгий мир с главным соперником",
        tier = 0, success = 50, stage = 4) {
        way("Торговое соглашение", CIVICS, COHESION, years = 2) {
            win("Торговля связала бывших врагов", pop = 8f, tech = COHESION to 1,
                aggression = -0.15f)
            lose("Договор нарушен ради выгоды", severity = 0, aggression = 0.1f)
        }
        way("Военный альянс", ASTRO, CIVICS, years = 2) {
            win("Общая защита от всех", tech = CIVICS to 1, tech2 = COHESION to 1)
            lose("Альянс втянул в чужую войну", pop = -8f, severity = 1, aggression = 0.15f)
        }
        way("Культурный обмен", COHESION, CYBER, years = 3) {
            win("Взаимопонимание выросло", tech = COHESION to 1, tech2 = CYBER to 1,
                aggression = -0.1f)
            lose("Культура размылась", severity = 0)
        }
    }

    boon("Технологический скачок", "Создан сильный искусственный интеллект",
        tier = 0, success = 45, stage = 4, minTech = CYBER to 2) {
        way("Открытая разработка", CYBER, CIVICS, years = 3) {
            win("Научный бум", tech = CYBER to 2)
            lose("ИИ вышел из-под контроля", pop = -10f, severity = 2)
        }
        way("Военное применение", CYBER, ASTRO, years = 2) {
            win("Армия непобедима", tech = CYBER to 2)
            lose("ИИ начал войну против создателей", pop = -20f, severity = 2, aggression = 0.25f)
        }
        way("Коммерческое использование", CYBER, ENERGY, years = 2) {
            win("Производительность выросла", pop = 8f, tech = CYBER to 2)
            lose("Мелкие компании разорены", pop = -5f, severity = 1)
        }
    }

    boon("Открытие экзопланеты", "Найдена обитаемая планета в соседней системе",
        tier = 0, success = 35, stage = 4) {
        way("Государственная миссия", ASTRO, CIVICS, years = 10) {
            win("Престиж и новые технологии", tech = ASTRO to 2)
            lose("Миссия провалилась, деньги на ветер", severity = 0)
        }
        way("Частная экспедиция", ASTRO, ENERGY, years = 8) {
            win("Быстрый технологический рывок", pop = 3f, tech = ASTRO to 2)
            lose("Корабль потерян в космосе", pop = -4f, severity = 1)
        }
        way("Международная кооперация", ASTRO, CIVICS, years = 12) {
            win("Общая миссия сплотила мир", tech = ASTRO to 1, tech2 = COHESION to 1,
                aggression = -0.1f)
            lose("Страны поссорились из-за прав", severity = 0, aggression = 0.1f)
        }
    }

    boon("Эрадикация болезни", "Малярия и ВИЧ полностью побеждены",
        tier = 0, success = 60, stage = 3) {
        way("Глобальная кампания", BIO, CIVICS, years = 5) {
            win("Болезнь исчезла, население растёт", pop = 15f, tech = BIO to 1)
            lose("Кампания слишком дорога, бюджет пуст", severity = 0)
        }
        way("Локальные программы", BIO, COHESION, years = 3) {
            win("Точечное улучшение медицины", tech = BIO to 2)
            lose("Болезнь вернулась из соседних стран", pop = -6f, severity = 1)
        }
        way("Генная терапия", BIO, CYBER, years = 2) {
            win("Наследственная защита", pop = 10f, tech = BIO to 1)
            lose("Мутации создали новый вирус", pop = -12f, severity = 2)
        }
    }

    boon("Экономический бум", "Производство выросло благодаря инновациям",
        tier = 0, success = 55, stage = 4) {
        way("Инвестиции в инфраструктуру", ENERGY, ASTRO, years = 3) {
            win("Инфраструктура обновлена", pop = 15f, tech = ENERGY to 1)
            lose("Инфляция съела весь рост", severity = 0)
        }
        way("Налоговые льготы", CIVICS, ENERGY, years = 2) {
            win("Бизнес вложился в энергетику", pop = 10f, tech = ENERGY to 2)
            lose("Разрыв между богатыми и бедными вырос", severity = 1, aggression = 0.15f)
        }
        way("Социальные программы", CIVICS, COHESION, years = 3) {
            win("Общество стало устойчивее", pop = 15f, tech = COHESION to 1, aggression = -0.1f)
            lose("Бюджет истощён, долги растут", severity = 0)
        }
    }

    boon("Культурный ренессанс", "Взрыв искусства, науки и философии",
        tier = 0, success = 50, stage = 3) {
        way("Государственное финансирование", CIVICS, COHESION, years = 5) {
            win("Все ветки продвинулись", allTech = 1)
            lose("Искусство стало пропагандой", severity = 0, aggression = 0.1f)
        }
        way("Частные меценаты", COHESION, ENERGY, years = 4) {
            win("Наука и искусство расцвели", allTech = 1, tech = CYBER to 1)
            lose("Меценаты диктуют свои условия", severity = 0)
        }
        way("Свободное творчество", COHESION, CIVICS, years = 3) {
            win("Свобода дала плоды", allTech = 1, aggression = -0.05f)
            lose("Хаос и размывание норм", severity = 1, aggression = 0.15f)
        }
    }

    boon("Экологическое восстановление", "Леса и океаны начали восстанавливаться",
        tier = 0, success = 45, stage = 3, worlds = WorldKind.OCEAN) {
        way("Строгие законы", CIVICS, BIO, years = 5) {
            win("Природа отдохнула", pop = 5f, tech = BIO to 1)
            lose("Экономика замедлилась из-за запретов", severity = 0)
        }
        way("Технологии очистки", BIO, ENERGY, years = 4) {
            win("Вода и воздух чисты", tech = BIO to 2)
            lose("Технологии не справились с объёмом", severity = 0)
        }
        way("Общественные инициативы", COHESION, CIVICS, years = 6) {
            win("Общество само взялось за дело", tech = BIO to 1, tech2 = COHESION to 1,
                aggression = -0.1f)
            lose("Инициативы слишком медленные", severity = 0)
        }
    }

    boon("Открытие новых земель", "Обнаружен крупный неизведанный массив суши",
        tier = 0, success = 40, stage = 2, worlds = WorldKind.OCEAN) {
        way("Колонизация", ASTRO, COHESION, years = 8) {
            win("Новые земли заселены", pop = 20f, tech = ASTRO to 1)
            lose("Колонисты погибли от болезней", pop = -8f, severity = 1)
        }
        way("Научная база", ASTRO, CYBER, years = 6) {
            win("Новые знания о планете", tech = ASTRO to 2)
            lose("База заброшена из-за затрат", severity = 0)
        }
        way("Туристический рай", CIVICS, COHESION, years = 5) {
            win("Новый источник дохода", pop = 15f)
            lose("Экосистема уничтожена туристами", pop = -4f, severity = 1)
        }
    }

    boon("Мирный договор", "Крупные войны прекращены на десять лет",
        tier = 0, success = 50, stage = 4) {
        way("Разоружение", CIVICS, COHESION, years = 5) {
            win("Оружие уничтожено, мир прочен", pop = 20f, tech = COHESION to 1,
                aggression = -0.25f)
            lose("Оружие попало к террористам", pop = -6f, severity = 1, aggression = 0.2f)
        }
        way("Экономическая интеграция", CIVICS, ENERGY, years = 4) {
            win("Общий рынок связал страны", pop = 15f, tech = ENERGY to 1, aggression = -0.15f)
            lose("Интеграция провалилась, санкции", severity = 0)
        }
        way("Культурный обмен", COHESION, CYBER, years = 3) {
            win("Вражда сменилась интересом", pop = 15f, tech = COHESION to 1, aggression = -0.1f)
            lose("Конфликты вернулись из-за различий", severity = 1, aggression = 0.15f)
        }
    }

    boon("Прорыв в образовании", "Всеобщая грамотность достигнута",
        tier = 0, success = 60, stage = 3) {
        way("Государственная программа", CIVICS, CYBER, years = 5) {
            win("Образование стало всеобщим", pop = 15f, tech = CYBER to 1)
            lose("Программа слишком дорога", severity = 0)
        }
        way("Онлайн-образование", CYBER, COHESION, years = 3) {
            win("Знания доступны каждому", tech = CYBER to 2)
            lose("Сеть недоступна бедным", severity = 0, aggression = 0.1f)
        }
        way("Частные инициативы", COHESION, CIVICS, years = 4) {
            win("Школы открылись повсюду", pop = 10f, tech = CYBER to 1)
            lose("Качество образования упало", severity = 0)
        }
    }

    boon("Демографический взрыв", "Рождаемость выросла благодаря медицине",
        tier = 0, success = 55, stage = 3) {
        way("Поддержка семей", CIVICS, COHESION, years = 3) {
            win("Рабочих рук стало больше", pop = 25f)
            lose("Ресурсы не выдержали нагрузки", pop = -6f, severity = 1)
        }
        way("Урбанизация", ASTRO, ENERGY, years = 5) {
            win("Города приняли новых жителей", pop = 20f, tech = ENERGY to 1)
            lose("Города переполнены, антисанитария", pop = -8f, severity = 1)
        }
        way("Миграция", COHESION, CIVICS, years = 4) {
            win("Население перераспределилось", pop = 20f, tech = COHESION to 1,
                aggression = -0.05f)
            lose("Мигранты не интегрировались", severity = 1, aggression = 0.15f)
        }
    }

    boon("Космическое открытие", "Найдены следы древней жизни на Марсе",
        tier = 0, success = 35, stage = 4, minTech = ASTRO to 1) {
        way("Государственная миссия", ASTRO, CIVICS, years = 6) {
            win("Открытие века", tech = ASTRO to 2, tech2 = COHESION to 1)
            lose("Миссия провалилась, позор", severity = 0)
        }
        way("Международная кооперация", ASTRO, CIVICS, years = 8) {
            win("Общая слава сплотила мир", tech = ASTRO to 2, aggression = -0.1f)
            lose("Страны поссорились из-за славы", severity = 0, aggression = 0.1f)
        }
        way("Частная компания", ASTRO, ENERGY, years = 5) {
            win("Быстрая экспедиция удалась", pop = 5f, tech = ASTRO to 2)
            lose("Компания обанкротилась", severity = 0)
        }
    }

    boon("Археологическое открытие", "Найдена древняя высокоразвитая цивилизация",
        tier = 0, success = 45, stage = 3) {
        way("Научная экспедиция", CYBER, ASTRO, years = 4) {
            win("Наследие предков изучено", allTech = 1)
            lose("Экспедиция исчезла в руинах", pop = -4f, severity = 1)
        }
        way("Технологический анализ", CYBER, ENERGY, years = 3) {
            win("Древние технологии работают", allTech = 1, tech = CYBER to 1)
            lose("Технологии оказались опасны", pop = -10f, severity = 2)
        }
        way("Туристический объект", CIVICS, COHESION, years = 5) {
            win("Руины приносят доход", pop = 5f, allTech = 1)
            lose("Объект разрушен толпами", severity = 0)
        }
    }

    boon("Энергетическая независимость", "Полный переход на возобновляемую энергию",
        tier = 0, success = 50, stage = 4) {
        way("Солнечная энергия", ENERGY, ASTRO, years = 8) {
            win("Солнце кормит планету", pop = 5f, tech = ENERGY to 2)
            lose("Зимой солнца не хватает", severity = 0)
        }
        way("Ветряные фермы", ENERGY, BIO, years = 6) {
            win("Воздух стал чище", tech = ENERGY to 2, tech2 = BIO to 1)
            lose("Штиль вызвал блэкауты", pop = -5f, severity = 1)
        }
        way("Термояд", ENERGY, CYBER, years = 10) {
            win("Энергия стала бесконечной", tech = ENERGY to 2, tech2 = CYBER to 1)
            lose("Реактор не запустился, авария", pop = -10f, severity = 2)
        }
    }

    boon("Глобальное сотрудничество", "Все страны работают над общей целью",
        tier = 0, success = 40, stage = 4) {
        way("Новый мировой совет", CIVICS, COHESION, years = 6) {
            win("Мир действует как одно целое", allTech = 1, tech = COHESION to 1,
                aggression = -0.2f)
            lose("Совет утонул в бюрократии", severity = 0)
        }
        way("Региональные союзы", COHESION, CIVICS, years = 4) {
            win("Соседи договорились", allTech = 1, aggression = -0.1f)
            lose("Союзы начали враждовать", severity = 1, aggression = 0.2f)
        }
        way("ИИ-координатор", CYBER, CIVICS, years = 5) {
            win("Алгоритмы согласовали всех", allTech = 1, tech = CYBER to 1, aggression = -0.15f)
            lose("ИИ установил диктатуру", pop = -12f, severity = 2, aggression = 0.25f)
        }
    }
}.build()