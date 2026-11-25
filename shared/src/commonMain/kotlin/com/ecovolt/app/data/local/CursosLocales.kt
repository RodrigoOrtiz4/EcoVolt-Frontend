package com.ecovolt.app.data.local

import com.ecovolt.app.model.BloqueLeccion
import com.ecovolt.app.model.Curso
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.NivelCurso
import com.ecovolt.app.model.Opcion
import com.ecovolt.app.model.Pregunta
import com.ecovolt.app.model.TipoBloque

// Cursos escritos dentro de la app mientras el backend todavía no los sirve.
// Cuando exista la tabla de cursos, se cambia CursosLocales por FuenteCursosRemota en App.kt
// y este archivo puede borrarse (o quedarse como respaldo sin internet).
//
// Ids: curso = 1, 2, 3...; lección = curso * 100 + orden; pregunta = curso * 1000 + número;
// opción = pregunta * 10 + posición. Así no chocan cuando se pasen a la base de datos.
object CursosLocales {

    val cursos: List<Curso> by lazy { listOf(
            energiaEnMiEscuela(), iluminacionEficiente(), equiposYClima(),
            reciboYTarifas(), auditoriaEnergetica()
        ) }

    // ---------------------------------------------------------------- Curso 1

    private fun energiaEnMiEscuela(): Curso {
        val preguntas = listOf(
            pregunta(
                1001, "¿En qué unidad se mide la energía eléctrica que cobra CFE?",
                correcta = 1,
                "Watts (W)", "Kilowatt-hora (kWh)", "Volts (V)", "Amperes (A)",
                explicacion = "CFE cobra la energía que se usó, y esa se mide en kWh. Los watts miden la potencia de un aparato, no cuánto gastó."
            ),
            pregunta(
                1002, "Un aparato de 1,000 W está encendido 2 horas. ¿Cuánta energía usó?",
                correcta = 2,
                "0.5 kWh", "1 kWh", "2 kWh", "2,000 kWh",
                explicacion = "Energía = potencia × horas ÷ 1000. Entonces 1,000 W × 2 h ÷ 1000 = 2 kWh."
            ),
            pregunta(
                1003, "El viernes el medidor marcó 1,925.7 kWh y el lunes 1,938.1 kWh. ¿Cuánto se gastó el fin de semana?",
                correcta = 0,
                "12.4 kWh", "1,938.1 kWh", "3,863.8 kWh", "No se puede saber",
                explicacion = "El medidor va sumando. Lo gastado en un periodo es la lectura actual menos la anterior: 1,938.1 − 1,925.7 = 12.4 kWh."
            ),
            pregunta(
                1004, "¿Qué es el consumo fantasma?",
                correcta = 0,
                "La energía que gastan los aparatos cuando nadie los está usando",
                "Un error del medidor de CFE",
                "La energía que producen los paneles solares",
                "La energía que se usa durante las clases",
                explicacion = "Es la energía de equipos en espera, cargadores conectados o luces olvidadas. EcoVolt lo detecta con las lecturas de viernes y lunes."
            ),
            pregunta(
                1005, "Ves luces y un ventilador encendidos en un salón vacío. ¿Qué haces?",
                correcta = 1,
                "Nada, no es mi salón",
                "Los apago si puedo y lo reporto en EcoVolt",
                "Espero a que alguien más lo vea",
                "Desconecto el medidor de la escuela",
                explicacion = "Apagar lo que no se usa ahorra al momento, y el reporte ayuda a la dirección a encontrar dónde se repite el problema."
            )
        )
        return Curso(
            id = 1,
            titulo = "Energía en mi escuela",
            descripcion = "Qué es un kWh, cómo se lee el medidor y por qué importa el consumo fantasma.",
            icono = "⚡",
            nivel = NivelCurso.BASICO,
            duracionMinutos = 15,
            lecciones = listOf(
                Leccion(
                    id = 101, orden = 1, titulo = "¿Qué es un kilowatt-hora?", duracionMinutos = 4,
                    resumen = "La unidad con la que se mide y se paga la energía.",
                    bloques = listOf(
                        parrafo("La energía eléctrica que usa la escuela se mide en kilowatt-hora (kWh). Un kWh es la energía que usa un aparato de 1,000 watts encendido durante una hora."),
                        dato("La fórmula", "Energía (kWh) = potencia (W) × horas de uso ÷ 1000"),
                        ejemplo("Un salón con 8 lámparas LED", "8 lámparas de 30 W suman 240 W. En una hora gastan 0.24 kWh y en una jornada de 6 horas, 1.44 kWh."),
                        parrafo("Los watts dicen qué tan rápido usa energía un aparato; los kWh dicen cuánta energía usó en total. Por eso el recibo de CFE habla de kWh.")
                    )
                ),
                Leccion(
                    id = 102, orden = 2, titulo = "El medidor de la escuela", duracionMinutos = 4,
                    resumen = "Cómo saber cuánto se gastó con solo dos lecturas.",
                    bloques = listOf(
                        parrafo("CFE instala un medidor que va sumando todos los kWh que usa la escuela. El número nunca baja: cada lectura es igual o mayor que la anterior."),
                        parrafo("Para saber cuánto se gastó en un periodo se resta la lectura anterior a la lectura actual."),
                        ejemplo("Un fin de semana", "Si el viernes el medidor marcaba 1,925.7 kWh y el lunes 1,938.1 kWh, el fin de semana se gastaron 12.4 kWh."),
                        dato("Por eso EcoVolt pide dos lecturas", "El viernes de 13:00 a 15:00 h, al cerrar, y el lunes de 7:30 a 9:00 h, antes de abrir. La resta muestra lo que se gastó con la escuela vacía.")
                    )
                ),
                Leccion(
                    id = 103, orden = 3, titulo = "Consumo fantasma", duracionMinutos = 4,
                    resumen = "La energía que se va cuando nadie está usando nada.",
                    bloques = listOf(
                        parrafo("El consumo fantasma es la energía que se gasta cuando nadie usa los aparatos. Pasa sobre todo de noche y en fines de semana."),
                        lista(
                            "Dónde se esconde",
                            "Proyectores y pantallas en modo de espera",
                            "Computadoras suspendidas en lugar de apagadas",
                            "Cargadores conectados sin teléfono",
                            "Luces de baños o del patio encendidas el fin de semana"
                        ),
                        dato("Cómo lo detecta EcoVolt", "Si con la escuela cerrada se gastan más de 5 kWh en el fin de semana, la app lo marca como consumo fantasma y lo avisa en el Inicio y en Consejos.")
                    )
                ),
                Leccion(
                    id = 104, orden = 4, titulo = "Mi papel en el ahorro", duracionMinutos = 3,
                    resumen = "Lo que cada persona de la escuela puede hacer.",
                    bloques = listOf(
                        parrafo("Ahorrar energía es trabajo de todos: quien toma las lecturas, la dirección que atiende los reportes y cada alumno y docente."),
                        lista(
                            null,
                            "Apaga luces y equipos al salir del salón",
                            "Aprovecha la luz natural",
                            "Reporta en EcoVolt lo que veas encendido sin uso",
                            "Comparte lo que aprendas con tu familia"
                        ),
                        ejemplo("Un buen reporte", "Elige el tipo, escribe el área (por ejemplo \"Salón 3B\") y agrega una foto sin personas. Así la dirección lo encuentra y lo resuelve más rápido.")
                    )
                )
            ),
            evaluacionInicial = preguntas,
            evaluacionFinal = preguntas
        )
    }

    // ---------------------------------------------------------------- Curso 2

    private fun iluminacionEficiente(): Curso {
        val preguntas = listOf(
            pregunta(
                2001, "¿Qué tipo de lámpara gasta menos energía para dar la misma luz?",
                correcta = 0,
                "LED", "Incandescente", "Halógena", "Todas gastan igual",
                explicacion = "La LED convierte más energía en luz y menos en calor, por eso gasta menos para iluminar lo mismo."
            ),
            pregunta(
                2002, "Comparada con una incandescente que da la misma luz, una lámpara LED usa…",
                correcta = 2,
                "La misma energía", "Alrededor de 10 % menos", "Alrededor de 75 % menos", "El doble",
                explicacion = "Una LED usa alrededor de 75 % menos energía que una incandescente y dura muchas veces más."
            ),
            pregunta(
                2003, "Se fundió un tubo fluorescente. ¿Qué se hace con él?",
                correcta = 1,
                "Tirarlo a la basura común",
                "Llevarlo a un centro de acopio, porque contiene mercurio",
                "Romperlo para que ocupe menos espacio",
                "Dejarlo en el salón",
                explicacion = "Los tubos fluorescentes contienen mercurio; deben llevarse a un centro de acopio y nunca romperse."
            ),
            pregunta(
                2004, "Si se apagan 4 lámparas LED de 30 W durante 3 horas, ¿cuánta energía se ahorra?",
                correcta = 0,
                "0.36 kWh", "3.6 kWh", "12 kWh", "360 kWh",
                explicacion = "4 × 30 W = 120 W. 120 W × 3 h ÷ 1000 = 0.36 kWh."
            ),
            pregunta(
                2005, "Por la mañana entra mucha luz del sol al salón. ¿Qué conviene hacer?",
                correcta = 1,
                "Encender todas las lámparas",
                "Apagar las lámparas junto a la ventana",
                "Cerrar las cortinas y encender las luces",
                "Encender el proyector",
                explicacion = "La luz natural es gratis. Si el salón se ve bien, la fila junto a la ventana puede ir apagada."
            )
        )
        return Curso(
            id = 2,
            titulo = "Iluminación eficiente",
            descripcion = "Qué lámparas conviene usar, cómo aprovechar la luz del sol y cuándo apagar.",
            icono = "💡",
            nivel = NivelCurso.BASICO,
            duracionMinutos = 12,
            lecciones = listOf(
                Leccion(
                    id = 201, orden = 1, titulo = "Tipos de lámparas", duracionMinutos = 4,
                    resumen = "Incandescente, fluorescente y LED.",
                    bloques = listOf(
                        parrafo("No todas las lámparas gastan lo mismo para dar la misma luz. Las incandescentes convierten casi toda la energía en calor; las LED la convierten mucho más en luz."),
                        dato("LED", "Usa alrededor de 75 % menos energía que una incandescente que ilumina lo mismo y dura muchas veces más."),
                        parrafo("Los tubos fluorescentes están en medio: gastan menos que las incandescentes pero más que las LED. Contienen mercurio, así que no van a la basura común: se llevan a un centro de acopio.")
                    )
                ),
                Leccion(
                    id = 202, orden = 2, titulo = "Aprovecha la luz natural", duracionMinutos = 4,
                    resumen = "La luz del sol no cuesta.",
                    bloques = listOf(
                        parrafo("Abrir cortinas y persianas puede ser suficiente para buena parte de la mañana."),
                        lista(
                            "Ideas para el salón",
                            "Apaga la fila de lámparas junto a la ventana si el salón se ve bien",
                            "Mantén limpias ventanas y lámparas",
                            "Acomoda los lugares de lectura cerca de la luz"
                        ),
                        ejemplo("Cuánto se ahorra", "Si un salón apaga 4 de sus 8 lámparas LED de 30 W durante 3 horas, ahorra 0.36 kWh cada día.")
                    )
                ),
                Leccion(
                    id = 203, orden = 3, titulo = "Apagar al salir", duracionMinutos = 4,
                    resumen = "El hábito que más ahorra.",
                    bloques = listOf(
                        parrafo("Apagar la luz al salir siempre ahorra, aunque sea por poco tiempo. Con las lámparas LED no hay que esperar para apagarlas."),
                        dato("El guardián de la energía", "En cada grupo, un alumno por semana revisa luces, ventiladores y proyector al terminar la última clase."),
                        parrafo("Baños, pasillos y bodegas son los lugares donde más se olvidan las luces encendidas. Si las ves, repórtalas en EcoVolt.")
                    )
                )
            ),
            evaluacionInicial = preguntas,
            evaluacionFinal = preguntas
        )
    }

    // ---------------------------------------------------------------- Curso 3

    private fun equiposYClima(): Curso {
        val preguntas = listOf(
            pregunta(
                3001, "¿Qué es el modo de espera (standby)?",
                correcta = 0,
                "La energía que usa un equipo apagado con el control pero aún conectado",
                "Un modo que hace que el equipo no gaste nada",
                "El tiempo que tarda en encender un equipo",
                "Una función del medidor de CFE",
                explicacion = "Televisiones, proyectores, bocinas y cargadores siguen gastando mientras están conectados, aunque parezcan apagados."
            ),
            pregunta(
                3002, "¿Qué parte del consumo de una casa puede ser el modo de espera?",
                correcta = 0,
                "Entre 5 y 10 %", "Entre 50 y 60 %", "Más de 90 %", "Nada",
                explicacion = "Los equipos en espera pueden representar entre 5 y 10 % de la energía de una casa."
            ),
            pregunta(
                3003, "¿Cuál es la mejor forma de que el aula de medios no gaste el fin de semana?",
                correcta = 2,
                "Dejar las computadoras suspendidas",
                "Apagar solo los monitores",
                "Apagar los equipos y la regleta (o desconectarlos) el viernes",
                "Bajar el brillo de las pantallas",
                explicacion = "Apagar la regleta corta la energía de todos los equipos a la vez, incluido el modo de espera."
            ),
            pregunta(
                3004, "¿A qué temperatura conviene poner el aire acondicionado?",
                correcta = 1,
                "18 °C", "Alrededor de 25 °C", "16 °C", "La más baja posible",
                explicacion = "Alrededor de 25 °C es cómodo y cada grado más frío hace que el equipo trabaje más y gaste más."
            ),
            pregunta(
                3005, "Mientras el aire acondicionado está encendido, conviene…",
                correcta = 1,
                "Abrir las ventanas para que circule el aire",
                "Mantener puertas y ventanas cerradas",
                "Dejarlo encendido al salir para que el salón siga fresco",
                "Taparle la salida de aire",
                explicacion = "Con puertas y ventanas abiertas el aire frío se escapa y el equipo trabaja de más."
            )
        )
        return Curso(
            id = 3,
            titulo = "Equipos y aire acondicionado",
            descripcion = "El modo de espera, las regletas y cómo usar el clima sin desperdiciar.",
            icono = "🔌",
            nivel = NivelCurso.INTERMEDIO,
            duracionMinutos = 14,
            lecciones = listOf(
                Leccion(
                    id = 301, orden = 1, titulo = "El modo de espera", duracionMinutos = 5,
                    resumen = "Equipos que gastan aunque parezcan apagados.",
                    bloques = listOf(
                        parrafo("Muchos equipos siguen gastando energía aunque se apaguen con el control: televisiones, proyectores, bocinas, impresoras y cargadores. Es el modo de espera."),
                        dato("¿Cuánto es?", "El modo de espera puede representar entre 5 y 10 % de la energía de una casa."),
                        lista(
                            "Señales de que un equipo está en espera",
                            "Tiene una luz encendida",
                            "Muestra un reloj en la pantalla",
                            "Se enciende con el control remoto"
                        )
                    )
                ),
                Leccion(
                    id = 302, orden = 2, titulo = "Regletas y desconectar", duracionMinutos = 4,
                    resumen = "Apagar varios equipos de un solo golpe.",
                    bloques = listOf(
                        parrafo("Una regleta (multicontacto) con interruptor permite cortar la energía de varios equipos a la vez."),
                        ejemplo("Aula de medios", "Conecta computadoras, bocinas y proyector a regletas y apágalas el viernes. Así no gastan todo el fin de semana."),
                        dato("Computadoras", "Si no se usarán hasta el día siguiente, apágalas en lugar de suspenderlas.")
                    )
                ),
                Leccion(
                    id = 303, orden = 3, titulo = "Aire acondicionado y ventiladores", duracionMinutos = 5,
                    resumen = "De los equipos que más energía usan.",
                    bloques = listOf(
                        parrafo("El aire acondicionado (minisplit) es de los equipos que más energía usan en una escuela. Un ventilador de techo usa decenas de watts; un minisplit, más de mil."),
                        lista(
                            "Para usarlo bien",
                            "Ponlo alrededor de 25 °C: cada grado más frío gasta más",
                            "Cierra puertas y ventanas mientras esté encendido",
                            "Mantén limpios los filtros",
                            "Apágalo al salir del salón"
                        ),
                        ejemplo("Antes de encenderlo", "Si hace poco calor, prueba primero con el ventilador y abre ventanas de lados opuestos para que corra el aire.")
                    )
                )
            ),
            evaluacionInicial = preguntas,
            evaluacionFinal = preguntas
        )
    }

    // ---------------------------------------------------------------- Curso 4 (avanzado)

    private fun reciboYTarifas(): Curso {
        val preguntas = listOf(
            pregunta(
                4001, "En una casa con tarifa 1 (clima templado), ¿a partir de qué consumo promedio mensual CFE la pasa a la tarifa DAC?",
                correcta = 2,
                "150 kWh al mes", "200 kWh al mes", "Más de 250 kWh al mes", "Más de 1,000 kWh al mes",
                explicacion = "En la tarifa 1 el límite de alto consumo es de 250 kWh al mes en promedio. Si se rebasa, la casa pasa a DAC y pierde el subsidio."
            ),
            pregunta(
                4002, "¿Con qué consumo decide CFE si una casa entra a la tarifa DAC?",
                correcta = 1,
                "Con el recibo más alto del año",
                "Con el promedio mensual de los últimos 12 meses",
                "Con el consumo de diciembre",
                "Con el número de personas que viven ahí",
                explicacion = "Se usa el promedio móvil de los últimos 12 meses. Por eso un solo recibo alto no basta, pero tampoco se sale de DAC de un mes para otro."
            ),
            pregunta(
                4003, "Una escuela conectada en baja tensión tiene una demanda máxima de 18 kW. ¿Qué tarifa le corresponde?",
                correcta = 0,
                "PDBT (pequeña demanda en baja tensión)",
                "GDBT (gran demanda en baja tensión)",
                "DAC (doméstica de alto consumo)",
                "Tarifa 1",
                explicacion = "La PDBT es para servicios en baja tensión con demanda de hasta 25 kW. Arriba de 25 kW se usa la GDBT."
            ),
            pregunta(
                4004, "¿Cuál es la diferencia entre demanda (kW) y consumo (kWh)?",
                correcta = 3,
                "Son lo mismo con distinto nombre",
                "La demanda es lo que se paga y el consumo es un impuesto",
                "El consumo es la potencia más alta y la demanda es la energía del mes",
                "La demanda es cuánta potencia se usa al mismo tiempo; el consumo es la energía usada en todo el periodo",
                explicacion = "La demanda mide el pico de potencia (kW), por ejemplo todos los minisplits encendidos a la vez. El consumo suma la energía usada en el periodo (kWh)."
            ),
            pregunta(
                4005, "En las tarifas de gran demanda, ¿qué pasa si el factor de potencia baja de 90 %?",
                correcta = 1,
                "CFE da una bonificación",
                "CFE cobra un cargo extra",
                "No pasa nada",
                "Se corta el servicio de inmediato",
                explicacion = "Un factor de potencia bajo significa que la instalación usa la energía de forma poco eficiente: abajo de 90 % hay recargo y arriba hay bonificación."
            ),
            pregunta(
                4006, "Una escuela gastó 1,200 kWh y el precio de ejemplo es de \$3.00 por kWh. Si se suma el IVA de 16 %, ¿cuánto se paga por la energía?",
                correcta = 2,
                "\$3,600", "\$3,616", "\$4,176", "\$4,800",
                explicacion = "1,200 kWh × \$3.00 = \$3,600. El IVA es 16 % de eso (\$576), así que el total es \$3,600 + \$576 = \$4,176."
            )
        )
        return Curso(
            id = 4,
            titulo = "Tu recibo de luz y las tarifas de CFE",
            descripcion = "Tarifa DAC, la tarifa de la escuela, demanda contra consumo, factor de potencia y cómo calcular lo que se paga.",
            icono = "🧾",
            nivel = NivelCurso.AVANZADO,
            duracionMinutos = 22,
            lecciones = listOf(
                Leccion(
                    id = 401, orden = 1, titulo = "Tarifas de las casas y la DAC", duracionMinutos = 6,
                    resumen = "Por qué un hogar puede perder el subsidio.",
                    bloques = listOf(
                        parrafo("Las casas pagan con una tarifa doméstica que depende del clima de la localidad: de la 1 (clima templado) a la 1F (calor extremo). Mientras más calor hace, más energía se permite usar con subsidio."),
                        lista(
                            "Límite de alto consumo (promedio mensual)",
                            "Tarifa 1: 250 kWh",
                            "Tarifa 1A: 300 kWh",
                            "Tarifa 1B: 400 kWh",
                            "Tarifa 1C: 850 kWh",
                            "Tarifas 1D, 1E y 1F: de 1,000 a 2,500 kWh"
                        ),
                        dato("La tarifa DAC", "Si el promedio mensual de los últimos 12 meses rebasa el límite, CFE pasa la casa a la tarifa Doméstica de Alto Consumo (DAC): sin subsidio y con cargo fijo."),
                        ejemplo("Cómo sacar el promedio", "El recibo de casa es bimestral. Suma los kWh de los últimos 6 recibos y divide entre 12. Si da 270 kWh y la casa tiene tarifa 1, ya rebasó el límite de 250 kWh."),
                        parrafo("Para salir de DAC hay que bajar el consumo hasta que el promedio de 12 meses quede otra vez por debajo del límite. No es inmediato: toma varios meses.")
                    )
                ),
                Leccion(
                    id = 402, orden = 2, titulo = "La tarifa de la escuela", duracionMinutos = 6,
                    resumen = "PDBT, GDBT y por qué importa la demanda.",
                    bloques = listOf(
                        parrafo("Una escuela no paga tarifa doméstica. Su tarifa depende de la tensión a la que está conectada y de su demanda, es decir, de cuánta potencia usa al mismo tiempo."),
                        lista(
                            "Tarifas comunes",
                            "PDBT: pequeña demanda en baja tensión, hasta 25 kW",
                            "GDBT: gran demanda en baja tensión, más de 25 kW",
                            "GDMTO y GDMTH: gran demanda en media tensión (escuelas grandes con transformador propio)"
                        ),
                        dato("Demanda contra consumo", "La demanda (kW) es el pico de potencia; el consumo (kWh) es la energía de todo el periodo. En las tarifas de gran demanda se cobran las dos cosas."),
                        ejemplo("Bajar la demanda", "Si los 10 minisplits se encienden a la vez a las 8:00, la demanda se dispara. Encenderlos de forma escalonada da el mismo fresco con un pico menor.")
                    )
                ),
                Leccion(
                    id = 403, orden = 3, titulo = "Factor de potencia", duracionMinutos = 5,
                    resumen = "Qué tan bien aprovecha la instalación la energía.",
                    bloques = listOf(
                        parrafo("El factor de potencia indica qué parte de la energía que entrega CFE se convierte en trabajo útil. Los motores, compresores y balastros viejos lo bajan."),
                        dato("Cargo o bonificación", "En las tarifas de gran demanda, CFE hace un cargo si el factor de potencia baja de 90 % y da una bonificación si es mayor. El valor aparece en el recibo."),
                        lista(
                            "Cómo se mejora",
                            "Instalar un banco de capacitores (lo calcula un electricista)",
                            "Cambiar balastros y lámparas viejas por LED",
                            "Dar mantenimiento a motores, bombas y compresores"
                        )
                    )
                ),
                Leccion(
                    id = 404, orden = 4, titulo = "Calcula lo que se paga", duracionMinutos = 5,
                    resumen = "De los kWh del medidor a pesos.",
                    bloques = listOf(
                        parrafo("Para estimar el costo de la energía se multiplica el consumo por el precio del kWh de la tarifa. Después se suma el IVA de 16 %. Algunas tarifas también tienen cargo fijo y cargo por demanda."),
                        dato("La fórmula", "Costo ≈ (kWh × precio por kWh + cargo fijo) × 1.16"),
                        ejemplo("Con un precio de ejemplo", "1,200 kWh × \$3.00 = \$3,600. Con IVA: \$3,600 × 1.16 = \$4,176. El precio real cambia cada mes y por región: tómalo del recibo."),
                        parrafo("Con las lecturas de EcoVolt puedes estimar el gasto de una semana o de un fin de semana y saber cuánto dinero se perdió por consumo fantasma.")
                    )
                )
            ),
            evaluacionInicial = preguntas,
            evaluacionFinal = preguntas
        )
    }

    // ---------------------------------------------------------------- Curso 5 (avanzado)

    private fun auditoriaEnergetica(): Curso {
        val preguntas = listOf(
            pregunta(
                5001, "El aula de medios tiene 10 computadoras de 150 W que se usan 5 horas al día, 20 días al mes. ¿Cuánta energía gastan al mes?",
                correcta = 1,
                "15 kWh", "150 kWh", "1,500 kWh", "7.5 kWh",
                explicacion = "10 × 150 W × 5 h × 20 días = 150,000 Wh. Entre 1000: 150 kWh al mes."
            ),
            pregunta(
                5002, "Un minisplit de 1,200 W se usa 2 horas al día y un refrigerador que gasta en promedio 150 W está conectado las 24 horas. ¿Cuál gasta más energía al día?",
                correcta = 2,
                "El minisplit, porque tiene más watts",
                "Gastan lo mismo",
                "El refrigerador: 3.6 kWh contra 2.4 kWh",
                "No se puede saber sin el recibo",
                explicacion = "Minisplit: 1,200 W × 2 h = 2.4 kWh. Refrigerador: 150 W × 24 h = 3.6 kWh. Importan los watts y también las horas."
            ),
            pregunta(
                5003, "Del viernes a las 15:00 al lunes a las 7:00 la escuela está cerrada (64 horas). Si los equipos en espera suman 120 W, ¿cuánto consumo fantasma hay?",
                correcta = 0,
                "7.68 kWh", "0.12 kWh", "76.8 kWh", "1.92 kWh",
                explicacion = "120 W × 64 h = 7,680 Wh = 7.68 kWh. Rebasa los 5 kWh con los que EcoVolt avisa de consumo fantasma."
            ),
            pregunta(
                5004, "Se cambian 20 tubos de 40 W por tubos LED de 18 W. Se usan 8 horas al día, 200 días al año. ¿Cuánto se ahorra al año?",
                correcta = 3,
                "88 kWh", "176 kWh", "1,280 kWh", "704 kWh",
                explicacion = "Cada tubo ahorra 22 W. 22 W × 20 tubos × 8 h × 200 días = 704,000 Wh = 704 kWh al año."
            ),
            pregunta(
                5005, "Un cambio cuesta \$6,000 y ahorra \$2,000 al año. ¿En cuánto tiempo se recupera la inversión?",
                correcta = 1,
                "1 año", "3 años", "6 años", "Nunca se recupera",
                explicacion = "Tiempo de recuperación = inversión ÷ ahorro anual = \$6,000 ÷ \$2,000 = 3 años."
            ),
            pregunta(
                5006, "En septiembre la escuela gastó 1,250 kWh y en octubre 1,000 kWh. ¿Cuánto bajó el consumo?",
                correcta = 0,
                "20 %", "25 %", "250 %", "12.5 %",
                explicacion = "Bajó 250 kWh. Se divide entre el valor anterior: 250 ÷ 1,250 = 0.20, es decir 20 %."
            )
        )
        return Curso(
            id = 5,
            titulo = "Auditoría energética de la escuela",
            descripcion = "Haz el inventario de equipos, calcula consumo y costo, elige qué cambiar primero y cuándo se recupera la inversión.",
            icono = "📊",
            nivel = NivelCurso.AVANZADO,
            duracionMinutos = 24,
            lecciones = listOf(
                Leccion(
                    id = 501, orden = 1, titulo = "Inventario de equipos", duracionMinutos = 6,
                    resumen = "Saber qué hay conectado y cuánto tiempo funciona.",
                    bloques = listOf(
                        parrafo("Una auditoría energética empieza con un inventario: recorrer la escuela y anotar cada equipo con su potencia y el tiempo que se usa."),
                        lista(
                            "Qué anotar de cada equipo",
                            "Área (por ejemplo, \"Aula de medios\")",
                            "Equipo y cantidad",
                            "Potencia en watts (viene en la etiqueta o en el manual)",
                            "Horas de uso al día y días de uso al mes"
                        ),
                        dato("La fórmula del inventario", "kWh al mes = cantidad × watts × horas al día × días al mes ÷ 1000"),
                        ejemplo("Aula de medios", "10 computadoras de 150 W, 5 horas al día, 20 días: 10 × 150 × 5 × 20 ÷ 1000 = 150 kWh al mes.")
                    )
                ),
                Leccion(
                    id = 502, orden = 2, titulo = "Dónde se va la energía", duracionMinutos = 6,
                    resumen = "Los watts no lo son todo: también cuentan las horas.",
                    bloques = listOf(
                        parrafo("Con el inventario se ordenan los equipos de mayor a menor consumo en kWh. Un equipo de pocos watts encendido muchas horas puede gastar más que uno potente que casi no se usa."),
                        ejemplo("Minisplit contra refrigerador", "Minisplit de 1,200 W por 2 horas: 2.4 kWh al día. Refrigerador que gasta en promedio 150 W las 24 horas: 3.6 kWh al día."),
                        dato("El fin de semana", "De viernes 15:00 a lunes 7:00 pasan 64 horas. 120 W en espera durante ese tiempo son 7.68 kWh de consumo fantasma."),
                        parrafo("Compara el total del inventario con lo que miden las lecturas de EcoVolt. Si las lecturas dan mucho más, hay equipos que no anotaste o que se quedan encendidos.")
                    )
                ),
                Leccion(
                    id = 503, orden = 3, titulo = "Calcula el ahorro", duracionMinutos = 6,
                    resumen = "Cuánto se deja de gastar con cada medida.",
                    bloques = listOf(
                        parrafo("El ahorro de un cambio es la diferencia de potencia multiplicada por el tiempo de uso. Para pasarlo a dinero se multiplica por el precio del kWh."),
                        ejemplo("Cambio a LED", "20 tubos de 40 W cambiados por LED de 18 W ahorran 22 W cada uno. Con 8 horas al día y 200 días: 22 × 20 × 8 × 200 ÷ 1000 = 704 kWh al año."),
                        dato("Porcentaje de ahorro", "Ahorro % = (consumo anterior − consumo nuevo) ÷ consumo anterior × 100. De 1,250 a 1,000 kWh: 250 ÷ 1,250 × 100 = 20 %.")
                    )
                ),
                Leccion(
                    id = 504, orden = 4, titulo = "Qué hacer primero", duracionMinutos = 6,
                    resumen = "Elegir medidas con la recuperación de la inversión.",
                    bloques = listOf(
                        parrafo("No todas las medidas cuestan lo mismo. Las de hábitos (apagar, desconectar, programar) no cuestan y van primero. Las que requieren comprar equipo se comparan por su tiempo de recuperación."),
                        dato("Tiempo de recuperación", "Años = inversión ÷ ahorro en pesos por año. Un cambio de \$6,000 que ahorra \$2,000 al año se paga solo en 3 años."),
                        lista(
                            "Orden recomendado",
                            "1. Hábitos sin costo: apagar luces, regletas el viernes, suspensión de computadoras",
                            "2. Cambios baratos con recuperación corta: LED, temporizadores",
                            "3. Inversiones grandes: equipos de aire eficientes, capacitores",
                            "4. Medir de nuevo con EcoVolt para comprobar el ahorro"
                        )
                    )
                )
            ),
            evaluacionInicial = preguntas,
            evaluacionFinal = preguntas
        )
    }

    // ---------------------------------------------------------------- Ayudantes para escribir menos

    private fun parrafo(texto: String) = BloqueLeccion(TipoBloque.PARRAFO, texto)
    private fun dato(titulo: String, texto: String) = BloqueLeccion(TipoBloque.DATO, texto, titulo)
    private fun ejemplo(titulo: String, texto: String) = BloqueLeccion(TipoBloque.EJEMPLO, texto, titulo)
    private fun lista(titulo: String?, vararg elementos: String) =
        BloqueLeccion(TipoBloque.LISTA, elementos.joinToString("\n"), titulo)

    // `correcta` es la posición (desde 0) de la opción correcta
    private fun pregunta(id: Int, enunciado: String, correcta: Int, vararg opciones: String, explicacion: String) =
        Pregunta(
            id = id,
            enunciado = enunciado,
            opciones = opciones.mapIndexed { i, texto -> Opcion(id = id * 10 + i, texto = texto, correcta = i == correcta) },
            explicacion = explicacion
        )
}
