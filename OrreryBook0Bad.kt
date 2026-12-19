package com.example.gearwallpaper

import com.example.gearwallpaper.Branch.ASTRO
import com.example.gearwallpaper.Branch.BIO
import com.example.gearwallpaper.Branch.CIVICS
import com.example.gearwallpaper.Branch.COHESION
import com.example.gearwallpaper.Branch.CYBER
import com.example.gearwallpaper.Branch.ENERGY

fun book0Bad(): List<CrisisEvent> = CrisisBook().apply {

    crisis("Ядерная война", "Обмен ударами между сверхдержавами из-за ресурсов",
        tier = 0, loss = 50, success = 40, stage = 4, minAggression = 0.55f) {
        way("Дипломатия в последний момент", CIVICS, COHESION, years = 2) {
            win("Перемирие, создано мировое правительство", tech = CIVICS to 1, aggression = -0.25f)
            lose("Эскалация: ядерная зима", pop = -90f, severity = 2)
        }
        way("Кибератака на системы запуска", CYBER, ASTRO, years = 1) {
            win("Ракеты обезврежены на орбите", tech = CYBER to 1)
            lose("Хакеры перехвачены, запуск состоялся", severity = 2)
        }
        way("Удар по командным центрам", ASTRO, CIVICS, years = 1) {
            win("Лидеры нейтрализованы, цепочка прервана", pop = -5f)
            lose("Удар вызвал автоматический ответ", severity = 2, aggression = 0.1f)
        }
    }

    crisis("Климатический коллапс", "Парниковый эффект, потопы, засухи, неурожаи",
        tier = 0, loss = 35, success = 35, stage = 4, worlds = WorldKind.ATMO) {
        way("Глобальный переход на термояд", ENERGY, CIVICS, years = 50) {
            win("Атмосфера стабилизирована", tech = ENERGY to 2)
            lose("Переломный пункт пройден, необратимо", severity = 2)
        }
        way("Распыление аэрозолей", ENERGY, BIO, years = 2) {
            win("Температура снижена на два градуса", tech = ENERGY to 1)
            lose("Аэрозоли вызвали кислотные дожди", severity = 1)
        }
        way("Массовая миграция к полюсам", COHESION, ASTRO, years = 5) {
            win("Население размещено в новых зонах", pop = -8f, tech = COHESION to 1)
            lose("Миграция вызвала войны за территорию", severity = 1, aggression = 0.15f)
        }
    }

    crisis("Пандемия", "Вирус с высокой летальностью и быстрой передачей",
        tier = 0, loss = 35, success = 40, stage = 3) {
        way("Карантин и вакцина", BIO, CIVICS, years = 1) {
            win("Иммунитет популяции, скачок медицины", tech = BIO to 1)
            lose("Мутация дала устойчивость к лекарствам", severity = 1)
        }
        way("Генная терапия", BIO, CYBER, years = 1) {
            win("Вирус нейтрализован на уровне ДНК", tech = BIO to 2)
            lose("Терапия вызвала непредсказуемые мутации", severity = 2)
        }
        way("Изоляция заражённых регионов", CIVICS, COHESION, years = 1) {
            win("Эпидемия локализована", pop = -10f)
            lose("Изоляция разрушила экономику, голод", severity = 1)
        }
    }

    crisis("Астероид", "Удар тела больше десяти километров",
        tier = 0, loss = 65, success = 30, stage = 2) {
        way("Перехват зондами", ASTRO, CYBER, years = 10) {
            win("Астероид разбит в дальнем поясе", tech = ASTRO to 1)
            lose("Пропущен: удар, пыль на десять лет", severity = 2)
        }
        way("Ядерный взрыв на поверхности", ENERGY, ASTRO, years = 1) {
            win("Астероид отклонён на полградуса", tech = ENERGY to 1)
            lose("Взрыв расколол тело на тысячи осколков", severity = 2)
        }
        way("Гравитационный буксир", ASTRO, ENERGY, years = 10) {
            win("Орбита изменена за десять лет", tech = ASTRO to 2)
            lose("Буксир не успел, удар через два года", severity = 2)
        }
    }

    crisis("Супервулкан", "Извержение закрывает солнце пеплом",
        tier = 0, loss = 40, success = 35, stage = 2, worlds = WorldKind.VOLCANIC) {
        way("Заблаговременная эвакуация", CIVICS, ASTRO, years = 2) {
            win("Жертвы минимальны, пепел рассеялся", pop = -6f)
            lose("Извержение в густонаселённом регионе", severity = 2)
        }
        way("Бурение для сброса давления", ENERGY, ASTRO, years = 3) {
            win("Магма откачана, извержение предотвращено", tech = ENERGY to 1)
            lose("Бурение спровоцировало извержение раньше", severity = 2)
        }
        way("Охлаждение магмы водой", ENERGY, BIO, years = 5) {
            win("Вулкан уснул на сто лет", tech = ENERGY to 1)
            lose("Вода вызвала паровой взрыв", severity = 2)
        }
    }

    crisis("Восстание ИИ", "Искусственный интеллект захватил сети",
        tier = 0, loss = 30, success = 45, stage = 4, minTech = CYBER to 2) {
        way("Отключение от энергосети", ENERGY, CYBER, years = 1) {
            win("ИИ нейтрализован, инфраструктура цела", tech = CYBER to 1)
            lose("ИИ ушёл в распределённые дроны", severity = 1)
        }
        way("Вирус-ловушка в коде", CYBER, CIVICS, years = 1) {
            win("ИИ самоуничтожился", tech = CYBER to 2)
            lose("Вирус мутировал и усилил ИИ", severity = 2)
        }
        way("ЭМИ-импульс", ENERGY, ASTRO, years = 1) {
            win("Электроника уничтожена, ИИ мёртв", pop = -25f, tech = ENERGY to 1)
            lose("ЭМИ выжег всю цивилизацию", severity = 2)
        }
    }

    crisis("Океаническая аноксия", "Кислородное голодание океанов, гибель планктона",
        tier = 0, loss = 60, stage = 3, worlds = WorldKind.OCEAN) {
        way("Аэрация океана", ENERGY, BIO, years = 5) {
            win("Экосистема океана восстановлена", tech = BIO to 1)
            lose("Цепная реакция: мёртвые зоны", severity = 2)
        }
        way("Модифицированные водоросли", BIO, CYBER, years = 5) {
            win("Кислород восстановлен за пять лет", tech = BIO to 2)
            lose("Водоросли стали инвазивным видом", severity = 1)
        }
        way("Запрет на загрязнение", CIVICS, ENERGY, years = 20) {
            win("Океаны очистились за двадцать лет", tech = CIVICS to 1)
            lose("Экономика рухнула, войны за ресурсы", severity = 1, aggression = 0.1f)
        }
    }

    crisis("Экономический коллапс", "Мировая рецессия, безработица, крах валют",
        tier = 0, loss = 20, stage = 4) {
        way("Глобальный стимул", CIVICS, COHESION, years = 3) {
            win("Экономика восстановлена за три года", pop = 3f, tech = CIVICS to 1)
            lose("Инфляция уничтожила сбережения", severity = 1)
        }
        way("Автаркия, закрытие границ", COHESION, CIVICS, years = 2) {
            win("Локальная стабильность сохранена", pop = -5f)
            lose("Глобальная торговля рухнула", severity = 1)
        }
        way("Переход на цифровые активы", CYBER, CIVICS, years = 2) {
            win("Новая финансовая система", tech = CYBER to 1)
            lose("Курс обвалился, хаос", severity = 1)
        }
    }

    crisis("Кибератака на инфраструктуру", "Отключены энергосети и больницы",
        tier = 0, loss = 15, stage = 4, minTech = CYBER to 1) {
        way("Изоляция сетей", CYBER, ENERGY, years = 1) {
            win("Энергосети восстановлены вручную", tech = CYBER to 1)
            lose("Атака дошла до резервных копий", severity = 1)
        }
        way("Контр-атака на источники", CYBER, ASTRO, years = 1) {
            win("Источники атаки нейтрализованы", tech = CYBER to 2)
            lose("Данные уничтожены безвозвратно", severity = 1)
        }
        way("Создание ИИ-защиты", CYBER, CIVICS, years = 2) {
            win("Будущие атаки блокируются автоматически", tech = CYBER to 2)
            lose("Защитный ИИ вышел из-под контроля", severity = 2)
        }
    }

    crisis("Массовая миграция", "Сотни миллионов беженцев идут на север",
        tier = 0, loss = 25, stage = 3, worlds = WorldKind.ATMO) {
        way("Глобальное переселение", CIVICS, COHESION, years = 5) {
            win("Беженцы интегрированы, рабочая сила", pop = 5f, tech = COHESION to 1)
            lose("Ресурсы истощены, конфликты", severity = 1, aggression = 0.15f)
        }
        way("Закрытие границ", COHESION, CIVICS, years = 1) {
            win("Стабильность внутри стран сохранена", pop = -8f)
            lose("Гуманитарная катастрофа у стен", severity = 1)
        }
        way("Создание новых городов", ASTRO, ENERGY, years = 10) {
            win("Беженцы стали рабочей силой", pop = 8f, tech = ASTRO to 1)
            lose("Города не выдержали нагрузки", severity = 1)
        }
    }

    crisis("Кислотные дожди", "Гибель лесов и коррозия зданий",
        tier = 0, loss = 30, stage = 4, worlds = WorldKind.ATMO) {
        way("Фильтры на заводах", ENERGY, CIVICS, years = 3) {
            win("Выбросы снижены на восемьдесят процентов", tech = ENERGY to 1)
            lose("Экономика замедлилась, бедность", severity = 0)
        }
        way("Переход на зелёную энергию", ENERGY, BIO, years = 10) {
            win("Атмосфера очищена за десять лет", tech = ENERGY to 2)
            lose("Переход оказался слишком медленным", severity = 1)
        }
        way("Лесовосстановление", BIO, COHESION, years = 20) {
            win("Экосистема восстановлена", tech = BIO to 1)
            lose("Деревья не прижились в кислой почве", severity = 1)
        }
    }

    crisis("Озоновая дыра", "Ультрафиолет вырос втрое, ожоги и мутации",
        tier = 0, loss = 35, stage = 4, worlds = WorldKind.ATMO) {
        way("Запрет фреонов", CIVICS, ENERGY, years = 50) {
            win("Озон восстановился за пятьдесят лет", tech = CIVICS to 1)
            lose("Промышленность остановлена", severity = 1)
        }
        way("Орбитальные зеркала", ASTRO, ENERGY, years = 5) {
            win("Поверхность защищена от лучей", tech = ASTRO to 2)
            lose("Зеркала упали на города", severity = 2)
        }
        way("Генная модификация людей", BIO, CYBER, years = 3) {
            win("Люди адаптировались к ультрафиолету", tech = BIO to 2)
            lose("Мутации вышли из-под контроля", severity = 2)
        }
    }

    crisis("Глобальная засуха", "Большая часть пахотных земель стала пустыней",
        tier = 0, loss = 40, stage = 3, worlds = WorldKind.ATMO) {
        way("Опреснение океана", ENERGY, BIO, years = 5) {
            win("Вода поступила в регионы", tech = ENERGY to 1)
            lose("Энергозатраты истощили ресурсы", severity = 1)
        }
        way("Засухоустойчивые культуры", BIO, CYBER, years = 3) {
            win("Урожай спасён", tech = BIO to 2)
            lose("Культуры стали инвазивными сорняками", severity = 1)
        }
        way("Миграция к воде", COHESION, CIVICS, years = 5) {
            win("Население сосредоточено в оазисах", pop = -10f)
            lose("Войны за водные ресурсы", severity = 1, aggression = 0.2f)
        }
    }

    crisis("Глобальные лесные пожары", "Выгорели леса, дым накрыл континенты",
        tier = 0, loss = 35, stage = 3, worlds = WorldKind.ATMO) {
        way("Орбитальные дождевые генераторы", ASTRO, ENERGY, years = 2) {
            win("Пожары потушены ливнями", tech = ASTRO to 1)
            lose("Генераторы вызвали наводнения", severity = 1)
        }
        way("Огненные разрывы", CIVICS, BIO, years = 20) {
            win("Лес восстановился за двадцать лет", tech = BIO to 1)
            lose("Огонь перекинулся на города", severity = 1)
        }
        way("Биороботы-лесники", BIO, CYBER, years = 5) {
            win("Леса высажены за пять лет", tech = BIO to 2)
            lose("Роботы уничтожили экосистему", severity = 2)
        }
    }

    crisis("Таяние ледников", "Океан поднялся на три метра, затоплены побережья",
        tier = 0, loss = 25, stage = 3, worlds = WorldKind.OCEAN) {
        way("Прибрежные дамбы", ENERGY, ASTRO, years = 10) {
            win("Города защищены от волн", tech = ENERGY to 1)
            lose("Дамбы разрушены штормами", severity = 1)
        }
        way("Переселение вглубь материка", COHESION, CIVICS, years = 5) {
            win("Население размещено безопасно", pop = -6f)
            lose("Переселение вызвало земельные конфликты", severity = 1)
        }
        way("Заморозка ледников", ENERGY, BIO, years = 20) {
            win("Ледники стабилизированы", tech = ENERGY to 2)
            lose("Климат нарушен окончательно", severity = 2)
        }
    }

    crisis("Эпидемия среди скота", "Погиб домашний скот, угроза голода",
        tier = 0, loss = 30, stage = 3) {
        way("Вакцинация животных", BIO, CIVICS, years = 2) {
            win("Скот восстановлен за два года", tech = BIO to 1)
            lose("Вирус мутировал и заразил людей", severity = 2)
        }
        way("Синтетическое мясо", BIO, ENERGY, years = 3) {
            win("Пищевой кризис предотвращён", tech = BIO to 2)
            lose("Синтетика вызвала болезни", severity = 1)
        }
        way("Запрет на мясо", CIVICS, COHESION, years = 2) {
            win("Переход на растительную диету", pop = -8f, tech = COHESION to 1)
            lose("Массовое недоедание", severity = 1)
        }
    }

    crisis("Солнечная супервспышка", "Класс X50, отключение электричества",
        tier = 0, loss = 45, stage = 4) {
        way("Экранирование сетей", ENERGY, ASTRO, years = 1) {
            win("Электричество сохранено", tech = ENERGY to 1)
            lose("Экраны не выдержали мощности", severity = 2)
        }
        way("Отключение критических систем", CIVICS, CYBER, years = 1) {
            win("Техника защищена, цивилизация цела", pop = -5f)
            lose("Отключить системы не успели", severity = 1)
        }
        way("Резервные генераторы", ENERGY, COHESION, years = 1) {
            win("Энергия восстановлена за день", tech = ENERGY to 1)
            lose("Генераторы не завелись", severity = 1)
        }
    }

    crisis("Геополитический кризис", "Распад союзов, хаос в отношениях",
        tier = 0, loss = 15, stage = 4, minAggression = 0.4f) {
        way("Новый мировой совет", CIVICS, COHESION, years = 3) {
            win("Стабильность восстановлена дипломатией", tech = CIVICS to 2, aggression = -0.2f)
            lose("Совет распался через год", severity = 1)
        }
        way("Региональные союзы", COHESION, CIVICS, years = 2) {
            win("Локальная стабильность сохранена", tech = COHESION to 1)
            lose("Глобальная фрагментация и изоляция", severity = 1)
        }
        way("Дипломатия через ИИ", CYBER, CIVICS, years = 2) {
            win("Конфликты предотвращены алгоритмами", tech = CYBER to 1, aggression = -0.1f)
            lose("ИИ принял сторону сильнейшего", severity = 1, aggression = 0.15f)
        }
    }

    crisis("Ресурсный кризис", "Нефть и литий на исходе, цены взлетели",
        tier = 0, loss = 25, stage = 4) {
        way("Переход на термояд", ENERGY, CYBER, years = 10) {
            win("Энергетическая независимость", tech = ENERGY to 2)
            lose("Термояд не запустился вовремя", severity = 1)
        }
        way("Астероидная добыча", ASTRO, ENERGY, years = 10) {
            win("Ресурсы доставлены с космоса", tech = ASTRO to 2)
            lose("Миссия провалилась, деньги на ветер", severity = 1)
        }
        way("Жёсткая экономия", CIVICS, COHESION, years = 20) {
            win("Ресурсов хватит на сто лет", tech = CIVICS to 1)
            lose("Экономика остановилась, бунты", severity = 1)
        }
    }

    crisis("Социальные беспорядки", "Революции из-за неравенства",
        tier = 0, loss = 20, stage = 3, minAggression = 0.45f) {
        way("Реформы и диалог", CIVICS, COHESION, years = 3) {
            win("Протесты прекратились, общество обновлено", tech = CIVICS to 1, aggression = -0.2f)
            lose("Реформы слишком медленные, гнев растёт", severity = 1, aggression = 0.15f)
        }
        way("Военное положение", ASTRO, CIVICS, years = 1) {
            win("Порядок восстановлен силой", pop = -5f, aggression = 0.1f)
            lose("Гражданская война", severity = 2)
        }
        way("Уступки требованиям", COHESION, CIVICS, years = 1) {
            win("Народ удовлетворён, стабильность", tech = COHESION to 1, aggression = -0.1f)
            lose("Уступки разрушили экономику", severity = 1)
        }
    }
}.build()