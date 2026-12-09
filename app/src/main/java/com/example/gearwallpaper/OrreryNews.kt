package com.example.gearwallpaper

import android.content.Context
import java.util.Random
import kotlin.math.max

class OrreryNews {
    val out = ArrayList<String>()

    private class Beat(val type: Int, val a: Int, val b: Int, val aux: String, val pri: Int)

    private val rng = Random(31415L)
    private var loaded = false
    private var emitT = 20f
    private var saveT = 0f

    private val nom = arrayOf(
        "Меркурий", "Венера", "Земля", "Луна", "Марс", "Юпитер", "Ио",
        "Европа", "Ганимед", "Каллисто", "Сатурн", "Титан", "Энцелад"
    )
    private val gen = arrayOf(
        "Меркурия", "Венеры", "Земли", "Луны", "Марса", "Юпитера", "Ио",
        "Европы", "Ганимеда", "Каллисто", "Сатурна", "Титана", "Энцелада"
    )
    private val prep = arrayOf(
        "Меркурии", "Венере", "Земле", "Луне", "Марсе", "Юпитере", "Ио",
        "Европе", "Ганимеде", "Каллисто", "Сатурне", "Титане", "Энцеладе"
    )
    private val inst = arrayOf(
        "Меркурием", "Венерой", "Землёй", "Луной", "Марсом", "Юпитером", "Ио",
        "Европой", "Ганимедом", "Каллисто", "Сатурном", "Титаном", "Энцеладом"
    )
    private val stages = arrayOf(
        "стерильный мир", "микробная жизнь", "сложная жизнь", "разумная жизнь",
        "индустриальная эпоха", "выход в космос", "межпланетная цивилизация", "мегаструктуры"
    )
    private val finales = arrayOf(
        "Уход", "Исход", "Унисон", "Великий сон", "Сад", "Сверхновая",
        "Гамма-всплеск", "Супервспышка", "Каскад обломков", "Пепел", "Тишина"
    )

    private val headers = arrayOf(
        "Новости %s:", "%s передаёт:", "С орбиты %s:", "Хроника %s:", "Вести с %s:"
    )
    private val tails = arrayOf(
        "", "", " Наблюдение продолжается.", " Станции держат связь.", " Подробности уточняются."
    )

    private val ambient = arrayOf(
        12 to "Гейзеры южного полюса выбросили лёд на сотни километров, наблюдатели фиксируют радуги.",
        12 to "Ледяная крошка осела на куполах станций, видимость восстановлена к концу смены.",
        11 to "Метановые дожди закрыли озёрные маршруты, паромы стоят до конца сезона.",
        11 to "Плотная атмосфера скрыла берега Кракена, зонды перешли на радиолокацию.",
        4 to "Пылевой сезон затянулся, купола переведены на замкнутый цикл.",
        4 to "Полярная шапка отступила на несколько километров, споры о причине продолжаются.",
        7 to "Подлёдный океан ответил на приливный резонанс гулом, станции слушают.",
        7 to "Трещины в коре сместились за ночь, карту линий обновляют.",
        6 to "Вулканы выбросили серу выше расчётной высоты, зонты наблюдения отошли дальше.",
        6 to "Лавовое озеро сменило берега, тепловые карты перерисованы.",
        5 to "Большое красное пятно сузилось, вихри по краю ускорились.",
        5 to "Радиационные пояса шумят, аппаратура на внутренних орбитах укрыта.",
        10 to "Кольца отзываются резонансом на проход пастушьих лун.",
        10 to "Ледяные крошки колец подсветили тень планеты тонкой полосой.",
        8 to "Собственное магнитное поле дало полярные сияния, редкое для луны зрелище.",
        8 to "Старая кора скрипит от приливов, сейсмосеть записала серию слабых толчков.",
        9 to "Древние кратеры занесло пылью, датировку пород уточняют заново.",
        9 to "Ночная сторона остыла до предела, тепловые насосы работают на максимуме.",
        3 to "Реголит поднялся над терминатором, электростатика мешает оптике.",
        3 to "Тень Земли прошла по морям, наблюдатели записали полный цикл.",
        2 to "Циклон в южном полушарии развернулся, океанские буи передают волну.",
        2 to "Ночная сторона мерцает огнями городов, орбитальные съёмки идут по расписанию.",
        1 to "Облачный слой обгоняет планету, суперротация держит скорость.",
        1 to "Давление у поверхности не меняется, зонды живут недолго.",
        0 to "Перепад температур на терминаторе достиг расчётного, швы конструкций держат.",
        0 to "Солнечная сторона раскалилась, ночная остыла, обход по узкой полосе."
    )

    private val pending = ArrayList<Beat>()
    private val bags = HashMap<Int, ArrayList<Int>>()
    private val recent = ArrayDeque<Int>()
    private val worldLock = FloatArray(13)
    private val typeLock = FloatArray(18)
    private val coverage = IntArray(13)

    private var prevStage = IntArray(0)
    private var prevColony = IntArray(0)
    private var prevPop = DoubleArray(0)
    private var prevRel = Array(3) { FloatArray(3) }
    private var prevFactions = 0
    private var prevDisc = 0
    private var prevArks = 0
    private var prevSettled = 0
    private var prevLost = 0
    private var prevFound = 0
    private var prevSwarm = 0f
    private var prevMega = 0f
    private var prevPhase = 0
    private var prevEpoch = 1
    private var prevProbe = false
    private var prevArk = false

    private fun sp(c: Context) = c.getSharedPreferences("orrery_news", Context.MODE_PRIVATE)

    private fun variants(t: Int) = if (t == 17) ambient.size else 5

    private fun next(type: Int): Int {
        val n = variants(type)
        var bag = bags[type]
        if (bag == null || bag.isEmpty()) {
            bag = ArrayList()
            for (i in 0 until n) bag.add(i)
            bag.shuffle(rng)
            bags[type] = bag
        }
        return bag.removeAt(bag.size - 1)
    }

    private fun add(type: Int, a: Int, b: Int, aux: String, pri: Int) {
        if (typeLock[type] > 0f) return
        if (a in worldLock.indices && worldLock[a] > 0f && pri < 3) return
        for (p in pending) if (p.type == type && p.a == a && p.b == b) return
        pending.add(Beat(type, a, b, aux, pri))
        while (pending.size > 12) pending.removeAt(0)
    }

    fun update(dt: Float, sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier,
               lg: OrreryLegacy, ctx: Context) {
        if (!loaded) {
            loaded = true
            load(ctx)
            baseline(sim, f, fr, lg)
            return
        }
        for (i in worldLock.indices) worldLock[i] = max(0f, worldLock[i] - dt)
        for (i in typeLock.indices) typeLock[i] = max(0f, typeLock[i] - dt)

        detect(sim, f, fr, lg)

        emitT -= dt
        if (emitT <= 0f && out.size < 3) {
            val line = take(sim)
            if (line != null) {
                out.add(line)
                emitT = 100f + rng.nextFloat() * 60f
            } else emitT = 20f
        }

        saveT += dt
        if (saveT >= 30f) { saveT = 0f; save(ctx) }
    }

    private fun baseline(sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier, lg: OrreryLegacy) {
        prevStage = IntArray(sim.bodies.size) { sim.bodies[it].stage }
        prevColony = IntArray(sim.bodies.size) { sim.bodies[it].colonyOf }
        prevPop = DoubleArray(sim.bodies.size) { sim.bodies[it].pop }
        for (i in 0 until 3) for (j in 0 until 3) prevRel[i][j] = f.relation(i, j)
        prevFactions = f.count()
        prevDisc = fr.discoveries.size
        prevArks = fr.arksSent
        prevSettled = fr.settled
        prevLost = fr.probesLost
        prevFound = lg.artifacts.count { it.found }
        prevSwarm = sim.swarm
        prevMega = sim.megaLevel
        prevPhase = lg.phase
        prevEpoch = lg.epoch
        prevProbe = fr.probe != null
        prevArk = fr.ark != null
    }

    private fun home(f: OrreryFactions, i: Int): Int {
        val h = f.homeOf(i)
        return if (h in nom.indices) h else 2
    }

    private fun detect(sim: OrrerySim, f: OrreryFactions, fr: OrreryFrontier, lg: OrreryLegacy) {
        for (i in sim.bodies.indices) {
            val b = sim.bodies[i]
            if (b.colonyOf >= 0 && prevColony[i] < 0) add(2, i, -1, "", 2)
            if (b.stage > prevStage[i] && b.stage >= 6) {
                add(4, i, -1, stages[b.stage.coerceIn(0, 7)], 1)
            }
            if (prevPop[i] > 1e6 && b.pop < prevPop[i] * 0.6) {
                add(16, i, -1, sim.popText(prevPop[i]) + " до " + sim.popText(b.pop), 2)
            }
            prevStage[i] = b.stage; prevColony[i] = b.colonyOf; prevPop[i] = b.pop
        }

        for (i in 0 until f.count()) for (j in i + 1 until f.count()) {
            val v = f.relation(i, j)
            val o = prevRel[i][j]
            val a = home(f, i); val b2 = home(f, j)
            if (v < -0.35f && o >= -0.35f) add(0, a, b2, "", 2)
            if (v > 0.35f && o <= 0.35f) add(1, a, b2, "", 2)
            prevRel[i][j] = v
        }

        if (f.count() > prevFactions) add(3, home(f, f.count() - 1), -1, "", 3)
        if (fr.discoveries.size > prevDisc) add(7, 2, -1, fr.discoveries.last().star, 2)
        if (fr.probe != null && !prevProbe) add(6, 2, -1, "", 1)
        if (fr.probesLost > prevLost) add(8, 2, -1, "", 1)
        if (fr.arksSent > prevArks) add(9, 2, -1, "", 3)
        if (fr.settled > prevSettled) add(10, 2, -1, "", 3)
        val found = lg.artifacts.count { it.found }
        if (found > prevFound) {
            val a = lg.artifacts.lastOrNull { it.found }
            if (a != null && a.body in nom.indices) add(5, a.body, -1, "", 2)
        }
        if (sim.swarm >= 1f && prevSwarm < 1f) add(11, 2, -1, "", 2)
        if (sim.megaLevel >= 1f && prevMega < 1f) add(12, 2, -1, "", 2)
        if (lg.phase == 2 && prevPhase != 2) {
            add(13, 2, -1, if (lg.id in finales.indices) finales[lg.id] else "финал", 3)
        }
        if (lg.phase == 4 && prevPhase != 4) {
            add(14, 2, -1, if (lg.id in finales.indices) finales[lg.id] else "финал", 3)
        }
        if (lg.epoch != prevEpoch) add(15, 2, -1, lg.epoch.toString(), 3)

        prevFactions = f.count()
        prevDisc = fr.discoveries.size
        prevArks = fr.arksSent
        prevSettled = fr.settled
        prevLost = fr.probesLost
        prevFound = found
        prevSwarm = sim.swarm
        prevMega = sim.megaLevel
        prevPhase = lg.phase
        prevEpoch = lg.epoch
        prevProbe = fr.probe != null
        prevArk = fr.ark != null
    }

    private fun take(sim: OrrerySim): String? {
        if (pending.isNotEmpty()) {
            var best = 0
            for (k in pending.indices) {
                val p = pending[k]; val q = pending[best]
                val cp = if (p.a in coverage.indices) coverage[p.a] else 0
                val cq = if (q.a in coverage.indices) coverage[q.a] else 0
                if (p.pri > q.pri || (p.pri == q.pri && cp < cq)) best = k
            }
            val beat = pending.removeAt(best)
            val s = render(beat)
            if (s != null) {
                typeLock[beat.type] = if (beat.type == 17) 240f else 900f
                if (beat.a in worldLock.indices) {
                    worldLock[beat.a] = 480f + rng.nextFloat() * 120f
                    coverage[beat.a]++
                }
                return s
            }
        }
        val v = next(17)
        val pair = ambient[v]
        if (worldLock[pair.first] > 0f) return null
        val s = header(pair.first) + " " + pair.second
        if (s.length > 160) return null
        remember(s)
        worldLock[pair.first] = 480f + rng.nextFloat() * 120f
        coverage[pair.first]++
        typeLock[17] = 200f
        return s
    }

    private fun header(body: Int): String {
        val h = headers[rng.nextInt(headers.size)]
        return String.format(h, gen[body])
    }

    private fun remember(s: String) {
        recent.addLast(s.hashCode())
        while (recent.size > 40) recent.removeFirst()
    }

    private fun render(beat: Beat): String? {
        for (attempt in 0 until 4) {
            val v = next(beat.type)
            val core = core(beat, v) ?: return null
            val tail = tails[rng.nextInt(tails.size)]
            val s = header(beat.a) + " " + core + tail
            if (s.length > 160) continue
            if (recent.contains(s.hashCode())) continue
            remember(s)
            return s
        }
        return null
    }

    private fun core(t: Beat, v: Int): String? {
        val a = t.a
        val b = if (t.b in nom.indices) t.b else -1
        return when (t.type) {
            0 -> when (v) {
                0 -> "Фронт с " + inst[b] + " обострился, флотилии вышли на перехват."
                1 -> "После месяцев боёв с " + inst[b] + " совет " + gen[a] + " признал потери тяжёлыми."
                2 -> "Патрули " + gen[a] + " открыли огонь по конвою " + gen[b] + "."
                3 -> "Переговоры с " + inst[b] + " сорваны, границы закрыты."
                else -> "Ударные группы " + gen[a] + " вошли в орбитальное пространство " + gen[b] + "."
            }
            1 -> when (v) {
                0 -> "После затяжных битв с " + inst[b] + " совет " + gen[a] + " решил найти общие точки соприкосновения."
                1 -> "Торговый коридор с " + inst[b] + " открыт, пошлины снижены."
                2 -> "Обмен наблюдателями с " + inst[b] + " начат, напряжённость спадает."
                3 -> "Казна " + gen[a] + " истощена, ассамблея голосует за мир с " + inst[b] + "."
                else -> "Грузы " + gen[b] + " допущены в порты " + gen[a] + " впервые за эпоху."
            }
            2 -> when (v) {
                0 -> "На " + prep[a] + " высажен первый десант, колония получила автономный статус."
                1 -> "Купола на " + prep[a] + " герметизированы, началось постоянное заселение."
                2 -> "Опорная база на " + prep[a] + " приняла первую смену."
                3 -> "На " + prep[a] + " подтверждён замкнутый цикл жизнеобеспечения."
                else -> "Колония на " + prep[a] + " вышла на самообеспечение."
            }
            3 -> when (v) {
                0 -> nom[a] + " объявил независимость, столичные советы больше не указ."
                1 -> "Совет " + gen[a] + " провозгласил суверенитет, метрополия признала факт."
                2 -> nom[a] + " отделился: собственные флот, казна и календарь."
                3 -> "Хартия " + gen[a] + " подписана, третья сила в системе."
                else -> "Флаг " + gen[a] + " поднят над столицей, переход власти завершён."
            }
            4 -> when (v) {
                0 -> "Ступень пройдена: " + t.aux + "."
                1 -> "Цивилизация " + gen[a] + " вышла на уровень «" + t.aux + "»."
                2 -> "Новый уклад на " + prep[a] + ": " + t.aux + "."
                3 -> "Летописцы " + gen[a] + " отмечают смену эпохи — " + t.aux + "."
                else -> "На " + prep[a] + " завершён переход: " + t.aux + "."
            }
            5 -> when (v) {
                0 -> "Под поверхностью " + gen[a] + " найден объект чужой работы, возраст около 40 млн лет."
                1 -> "Артефакт предшественников извлечён на " + prep[a] + ", комиссии спорят о датировке."
                2 -> "На " + prep[a] + " обнаружена конструкция, которой не должно быть."
                3 -> "Находка на " + prep[a] + " переписала учебники: кто-то был здесь раньше."
                else -> "Обломки чужой инженерии на " + prep[a] + " переданы в архивы."
            }
            6 -> when (v) {
                0 -> "Зонд ушёл за внешнее кольцо, сигнал ожидается через годы."
                1 -> "Разведывательный аппарат покинул систему, антенны держат узкий луч."
                2 -> "Стартовала дальняя разведка, цель за пределами известного."
                3 -> "Зонд пересёк границу системы, телеметрия идёт с задержкой."
                else -> "Аппарат дальней разведки вышел на гиперболическую траекторию."
            }
            7 -> when (v) {
                0 -> "Разведка подтвердила цель: " + t.aux + "."
                1 -> "В каталог внесена " + t.aux + ", расстояние уточнено."
                2 -> "Сигнал с дальнего зонда: у " + t.aux + " есть планеты."
                3 -> "Найдена пригодная цель — " + t.aux + "."
                else -> "Астрономы " + gen[a] + " подтверждают: " + t.aux + " досягаема."
            }
            8 -> when (v) {
                0 -> "Сигнал дальнего зонда потерян, причина неизвестна."
                1 -> "Разведчик замолчал на подлёте к цели, поиск прекращён."
                2 -> "Телеметрия оборвалась, аппарат признан утраченным."
                3 -> "Дальняя разведка не вернулась: тишина на всех каналах."
                else -> "Последний пакет повреждён, зонд не отвечает."
            }
            9 -> when (v) {
                0 -> "Ковчег покинул верфь, на борту первое поколение переселенцев."
                1 -> "Стартовал ковчег: курс за пределы системы, возврат не предусмотрен."
                2 -> "Верфи " + gen[a] + " спустили ковчег, экипаж ушёл в долгий рейс."
                3 -> "Ковчег набрал скорость, система осталась позади."
                else -> "Переселенческий корабль вышел из системы, связь раз в год."
            }
            10 -> when (v) {
                0 -> "Ковчег достиг цели, основана колония за пределами системы."
                1 -> "Пришло подтверждение: переселенцы живы, поселение растёт."
                2 -> "За границей системы поднялся новый флаг, колония принята в реестр."
                3 -> "Дальняя колония подала голос через годы пути."
                else -> "Переселение состоялось: у чужой звезды есть наш город."
            }
            11 -> when (v) {
                0 -> "Рой замкнулся, звезда отдаёт заметно больше энергии."
                1 -> "Коллекторы сомкнули оболочку, светимость звезды перераспределена."
                2 -> "Энергетический контур замкнут, дефицит мощности снят."
                3 -> "Роевые элементы вышли на устойчивые орбиты, оболочка полная."
                else -> "Звезда окружена: собранная мощность выросла на порядки."
            }
            12 -> when (v) {
                0 -> "Мегапроект завершён, инженерия вышла за планетный масштаб."
                1 -> "Стройка эпохи сдана, конструкция держит нагрузку."
                2 -> "Последний узел мегапроекта установлен, испытания пройдены."
                3 -> "Сооружение такой величины в системе одно, и оно работает."
                else -> "Мегаструктура принята в эксплуатацию, обслуживание передано роям."
            }
            13 -> when (v) {
                0 -> "Астрономы фиксируют аномалию, вероятен исход «" + t.aux + "»."
                1 -> "Прогноз на эпоху: " + t.aux + ". Подготовка идёт."
                2 -> "Наблюдатели предупреждают: возможен " + t.aux + "."
                3 -> "Расчёты сходятся к одному сценарию — " + t.aux + "."
                else -> "Советы уведомлены: ожидается " + t.aux + "."
            }
            14 -> when (v) {
                0 -> t.aux + " начался. Укрытия закрыты, кто успел."
                1 -> "Эпоха завершается: " + t.aux + "."
                2 -> t.aux + " прошёл по системе, счёт потерь ведут позже."
                3 -> "Свершилось: " + t.aux + ". Летописцы закрывают том."
                else -> t.aux + ". Дальше — тишина и работа наследников."
            }
            15 -> when (v) {
                0 -> "Началась эпоха " + t.aux + ", наследие предшественников в работе."
                1 -> "Новый отсчёт: эпоха " + t.aux + ", артефакты ждут исследователей."
                2 -> "Эпоха " + t.aux + " открыта, жизнь возвращается на миры."
                3 -> "Летопись начала том " + t.aux + "."
                else -> "Эпоха " + t.aux + ": первые поселения поднимаются из руин."
            }
            16 -> when (v) {
                0 -> "Коллапс на " + prep[a] + ": население упало с " + t.aux + "."
                1 -> "Катастрофа на " + prep[a] + ", уцелели немногие: с " + t.aux + "."
                2 -> "Города на " + prep[a] + " погасли, с " + t.aux + "."
                3 -> "На " + prep[a] + " обвал: с " + t.aux + "."
                else -> "Перепись на " + prep[a] + " показала обвал с " + t.aux + "."
            }
            else -> null
        }
    }

    private fun save(ctx: Context) {
        sp(ctx).edit()
            .putString("rec", recent.joinToString(","))
            .putString("cov", coverage.joinToString(","))
            .putFloat("emit", emitT)
            .apply()
    }

    private fun load(ctx: Context) {
        val p = sp(ctx)
        emitT = p.getFloat("emit", 20f)
        val r = p.getString("rec", "") ?: ""
        if (r.isNotEmpty()) for (t in r.split(',')) t.toIntOrNull()?.let { recent.addLast(it) }
        while (recent.size > 40) recent.removeFirst()
        val c = p.getString("cov", "") ?: ""
        if (c.isNotEmpty()) {
            val a = c.split(',')
            for (i in coverage.indices) if (i < a.size) coverage[i] = a[i].toIntOrNull() ?: 0
        }
    }

    fun wipe(ctx: Context) {
        sp(ctx).edit().clear().apply()
        loaded = false
        out.clear(); pending.clear(); bags.clear(); recent.clear()
        for (i in coverage.indices) coverage[i] = 0
        for (i in worldLock.indices) worldLock[i] = 0f
        for (i in typeLock.indices) typeLock[i] = 0f
        emitT = 20f
    }
}
