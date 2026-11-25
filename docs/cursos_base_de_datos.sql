-- =====================================================================
-- EcoVolt · Cursos de ahorro de energía
-- Tablas para que el backend sirva los cursos desde la base de datos.
-- Escrito para SQLite (el backend actual); funciona casi igual en MySQL
-- cambiando INTEGER PRIMARY KEY AUTOINCREMENT por INT AUTO_INCREMENT PRIMARY KEY.
--
-- La app ya está preparada: cuando exista GET /cursos, en App.kt se cambia
--   CursoRepository(FuenteCursosLocal(), ...)  por  CursoRepository(FuenteCursosRemota(api), ...)
-- El JSON esperado está en shared/.../data/remote/CursoDto.kt (un curso con sus lecciones,
-- bloques, preguntas y opciones en un solo objeto).
-- =====================================================================

CREATE TABLE IF NOT EXISTS cursos (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    titulo           TEXT    NOT NULL,
    descripcion      TEXT    NOT NULL,
    icono            TEXT    NOT NULL,                       -- emoji
    nivel            TEXT    NOT NULL CHECK (nivel IN ('basico', 'intermedio', 'avanzado')),
    duracion_minutos INTEGER NOT NULL,
    activo           INTEGER NOT NULL DEFAULT 1              -- 0 = oculto en la app
);

CREATE TABLE IF NOT EXISTS lecciones (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    curso_id         INTEGER NOT NULL REFERENCES cursos(id) ON DELETE CASCADE,
    orden            INTEGER NOT NULL,
    titulo           TEXT    NOT NULL,
    resumen          TEXT    NOT NULL,
    duracion_minutos INTEGER NOT NULL,
    UNIQUE (curso_id, orden)
);

-- Contenido de cada lección, un renglón por bloque
CREATE TABLE IF NOT EXISTS leccion_bloques (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    leccion_id  INTEGER NOT NULL REFERENCES lecciones(id) ON DELETE CASCADE,
    orden       INTEGER NOT NULL,
    tipo        TEXT    NOT NULL CHECK (tipo IN ('parrafo', 'dato', 'ejemplo', 'lista')),
    titulo      TEXT,                                       -- opcional en dato, ejemplo y lista
    texto       TEXT    NOT NULL,                           -- en 'lista', un elemento por renglón
    UNIQUE (leccion_id, orden)
);

-- momento: 'inicial', 'final' o 'ambas' (la misma pregunta en las dos evaluaciones)
CREATE TABLE IF NOT EXISTS preguntas (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    curso_id    INTEGER NOT NULL REFERENCES cursos(id) ON DELETE CASCADE,
    momento     TEXT    NOT NULL CHECK (momento IN ('inicial', 'final', 'ambas')),
    orden       INTEGER NOT NULL,
    enunciado   TEXT    NOT NULL,
    explicacion TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS opciones (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    pregunta_id INTEGER NOT NULL REFERENCES preguntas(id) ON DELETE CASCADE,
    orden       INTEGER NOT NULL,
    texto       TEXT    NOT NULL,
    correcta    INTEGER NOT NULL DEFAULT 0 CHECK (correcta IN (0, 1))
);

-- Avance de cada usuario (hoy se guarda en el teléfono; cuando exista
-- POST /cursos/{id}/progreso se guardará aquí)
CREATE TABLE IF NOT EXISTS progreso_cursos (
    usuario_id            INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    curso_id              INTEGER NOT NULL REFERENCES cursos(id) ON DELETE CASCADE,
    calificacion_inicial  INTEGER CHECK (calificacion_inicial BETWEEN 0 AND 100),
    calificacion_final    INTEGER CHECK (calificacion_final BETWEEN 0 AND 100),
    fecha_inicio          TEXT,                             -- AAAA-MM-DD
    fecha_fin             TEXT,
    PRIMARY KEY (usuario_id, curso_id)
);

CREATE TABLE IF NOT EXISTS progreso_lecciones (
    usuario_id  INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    leccion_id  INTEGER NOT NULL REFERENCES lecciones(id) ON DELETE CASCADE,
    fecha       TEXT    NOT NULL,
    PRIMARY KEY (usuario_id, leccion_id)
);

-- Respuestas de cada evaluación, para revisar qué contestó cada quien
CREATE TABLE IF NOT EXISTS respuestas_evaluacion (
    usuario_id  INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    pregunta_id INTEGER NOT NULL REFERENCES preguntas(id) ON DELETE CASCADE,
    momento     TEXT    NOT NULL CHECK (momento IN ('inicial', 'final')),
    opcion_id   INTEGER NOT NULL REFERENCES opciones(id),
    PRIMARY KEY (usuario_id, pregunta_id, momento)
);

-- ------------------------------------------------------------------
-- Datos: los mismos cursos que hoy trae la app en CursosLocales.kt
-- ------------------------------------------------------------------

-- Curso 1: Energía en mi escuela
INSERT INTO cursos (id, titulo, descripcion, icono, nivel, duracion_minutos, activo) VALUES (1, 'Energía en mi escuela', 'Qué es un kWh, cómo se lee el medidor y por qué importa el consumo fantasma.', '⚡', 'basico', 15, 1);
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (101, 1, 1, '¿Qué es un kilowatt-hora?', 'La unidad con la que se mide y se paga la energía.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (101, 1, 'parrafo', NULL, 'La energía eléctrica que usa la escuela se mide en kilowatt-hora (kWh). Un kWh es la energía que usa un aparato de 1,000 watts encendido durante una hora.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (101, 2, 'dato', 'La fórmula', 'Energía (kWh) = potencia (W) × horas de uso ÷ 1000');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (101, 3, 'ejemplo', 'Un salón con 8 lámparas LED', '8 lámparas de 30 W suman 240 W. En una hora gastan 0.24 kWh y en una jornada de 6 horas, 1.44 kWh.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (101, 4, 'parrafo', NULL, 'Los watts dicen qué tan rápido usa energía un aparato; los kWh dicen cuánta energía usó en total. Por eso el recibo de CFE habla de kWh.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (102, 1, 2, 'El medidor de la escuela', 'Cómo saber cuánto se gastó con solo dos lecturas.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (102, 1, 'parrafo', NULL, 'CFE instala un medidor que va sumando todos los kWh que usa la escuela. El número nunca baja: cada lectura es igual o mayor que la anterior.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (102, 2, 'parrafo', NULL, 'Para saber cuánto se gastó en un periodo se resta la lectura anterior a la lectura actual.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (102, 3, 'ejemplo', 'Un fin de semana', 'Si el viernes el medidor marcaba 1,925.7 kWh y el lunes 1,938.1 kWh, el fin de semana se gastaron 12.4 kWh.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (102, 4, 'dato', 'Por eso EcoVolt pide dos lecturas', 'El viernes de 13:00 a 15:00 h, al cerrar, y el lunes de 7:30 a 9:00 h, antes de abrir. La resta muestra lo que se gastó con la escuela vacía.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (103, 1, 3, 'Consumo fantasma', 'La energía que se va cuando nadie está usando nada.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (103, 1, 'parrafo', NULL, 'El consumo fantasma es la energía que se gasta cuando nadie usa los aparatos. Pasa sobre todo de noche y en fines de semana.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (103, 2, 'lista', 'Dónde se esconde', 'Proyectores y pantallas en modo de espera
Computadoras suspendidas en lugar de apagadas
Cargadores conectados sin teléfono
Luces de baños o del patio encendidas el fin de semana');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (103, 3, 'dato', 'Cómo lo detecta EcoVolt', 'Si con la escuela cerrada se gastan más de 5 kWh en el fin de semana, la app lo marca como consumo fantasma y lo avisa en el Inicio y en Consejos.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (104, 1, 4, 'Mi papel en el ahorro', 'Lo que cada persona de la escuela puede hacer.', 3);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (104, 1, 'parrafo', NULL, 'Ahorrar energía es trabajo de todos: quien toma las lecturas, la dirección que atiende los reportes y cada alumno y docente.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (104, 2, 'lista', NULL, 'Apaga luces y equipos al salir del salón
Aprovecha la luz natural
Reporta en EcoVolt lo que veas encendido sin uso
Comparte lo que aprendas con tu familia');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (104, 3, 'ejemplo', 'Un buen reporte', 'Elige el tipo, escribe el área (por ejemplo "Salón 3B") y agrega una foto sin personas. Así la dirección lo encuentra y lo resuelve más rápido.');
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (1001, 1, 'ambas', 1, '¿En qué unidad se mide la energía eléctrica que cobra CFE?', 'CFE cobra la energía que se usó, y esa se mide en kWh. Los watts miden la potencia de un aparato, no cuánto gastó.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10010, 1001, 1, 'Watts (W)', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10011, 1001, 2, 'Kilowatt-hora (kWh)', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10012, 1001, 3, 'Volts (V)', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10013, 1001, 4, 'Amperes (A)', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (1002, 1, 'ambas', 2, 'Un aparato de 1,000 W está encendido 2 horas. ¿Cuánta energía usó?', 'Energía = potencia × horas ÷ 1000. Entonces 1,000 W × 2 h ÷ 1000 = 2 kWh.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10020, 1002, 1, '0.5 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10021, 1002, 2, '1 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10022, 1002, 3, '2 kWh', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10023, 1002, 4, '2,000 kWh', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (1003, 1, 'ambas', 3, 'El viernes el medidor marcó 1,925.7 kWh y el lunes 1,938.1 kWh. ¿Cuánto se gastó el fin de semana?', 'El medidor va sumando. Lo gastado en un periodo es la lectura actual menos la anterior: 1,938.1 − 1,925.7 = 12.4 kWh.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10030, 1003, 1, '12.4 kWh', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10031, 1003, 2, '1,938.1 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10032, 1003, 3, '3,863.8 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10033, 1003, 4, 'No se puede saber', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (1004, 1, 'ambas', 4, '¿Qué es el consumo fantasma?', 'Es la energía de equipos en espera, cargadores conectados o luces olvidadas. EcoVolt lo detecta con las lecturas de viernes y lunes.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10040, 1004, 1, 'La energía que gastan los aparatos cuando nadie los está usando', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10041, 1004, 2, 'Un error del medidor de CFE', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10042, 1004, 3, 'La energía que producen los paneles solares', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10043, 1004, 4, 'La energía que se usa durante las clases', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (1005, 1, 'ambas', 5, 'Ves luces y un ventilador encendidos en un salón vacío. ¿Qué haces?', 'Apagar lo que no se usa ahorra al momento, y el reporte ayuda a la dirección a encontrar dónde se repite el problema.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10050, 1005, 1, 'Nada, no es mi salón', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10051, 1005, 2, 'Los apago si puedo y lo reporto en EcoVolt', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10052, 1005, 3, 'Espero a que alguien más lo vea', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (10053, 1005, 4, 'Desconecto el medidor de la escuela', 0);

-- Curso 2: Iluminación eficiente
INSERT INTO cursos (id, titulo, descripcion, icono, nivel, duracion_minutos, activo) VALUES (2, 'Iluminación eficiente', 'Qué lámparas conviene usar, cómo aprovechar la luz del sol y cuándo apagar.', '💡', 'basico', 12, 1);
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (201, 2, 1, 'Tipos de lámparas', 'Incandescente, fluorescente y LED.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (201, 1, 'parrafo', NULL, 'No todas las lámparas gastan lo mismo para dar la misma luz. Las incandescentes convierten casi toda la energía en calor; las LED la convierten mucho más en luz.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (201, 2, 'dato', 'LED', 'Usa alrededor de 75 % menos energía que una incandescente que ilumina lo mismo y dura muchas veces más.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (201, 3, 'parrafo', NULL, 'Los tubos fluorescentes están en medio: gastan menos que las incandescentes pero más que las LED. Contienen mercurio, así que no van a la basura común: se llevan a un centro de acopio.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (202, 2, 2, 'Aprovecha la luz natural', 'La luz del sol no cuesta.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (202, 1, 'parrafo', NULL, 'Abrir cortinas y persianas puede ser suficiente para buena parte de la mañana.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (202, 2, 'lista', 'Ideas para el salón', 'Apaga la fila de lámparas junto a la ventana si el salón se ve bien
Mantén limpias ventanas y lámparas
Acomoda los lugares de lectura cerca de la luz');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (202, 3, 'ejemplo', 'Cuánto se ahorra', 'Si un salón apaga 4 de sus 8 lámparas LED de 30 W durante 3 horas, ahorra 0.36 kWh cada día.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (203, 2, 3, 'Apagar al salir', 'El hábito que más ahorra.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (203, 1, 'parrafo', NULL, 'Apagar la luz al salir siempre ahorra, aunque sea por poco tiempo. Con las lámparas LED no hay que esperar para apagarlas.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (203, 2, 'dato', 'El guardián de la energía', 'En cada grupo, un alumno por semana revisa luces, ventiladores y proyector al terminar la última clase.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (203, 3, 'parrafo', NULL, 'Baños, pasillos y bodegas son los lugares donde más se olvidan las luces encendidas. Si las ves, repórtalas en EcoVolt.');
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (2001, 2, 'ambas', 1, '¿Qué tipo de lámpara gasta menos energía para dar la misma luz?', 'La LED convierte más energía en luz y menos en calor, por eso gasta menos para iluminar lo mismo.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20010, 2001, 1, 'LED', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20011, 2001, 2, 'Incandescente', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20012, 2001, 3, 'Halógena', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20013, 2001, 4, 'Todas gastan igual', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (2002, 2, 'ambas', 2, 'Comparada con una incandescente que da la misma luz, una lámpara LED usa…', 'Una LED usa alrededor de 75 % menos energía que una incandescente y dura muchas veces más.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20020, 2002, 1, 'La misma energía', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20021, 2002, 2, 'Alrededor de 10 % menos', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20022, 2002, 3, 'Alrededor de 75 % menos', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20023, 2002, 4, 'El doble', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (2003, 2, 'ambas', 3, 'Se fundió un tubo fluorescente. ¿Qué se hace con él?', 'Los tubos fluorescentes contienen mercurio; deben llevarse a un centro de acopio y nunca romperse.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20030, 2003, 1, 'Tirarlo a la basura común', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20031, 2003, 2, 'Llevarlo a un centro de acopio, porque contiene mercurio', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20032, 2003, 3, 'Romperlo para que ocupe menos espacio', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20033, 2003, 4, 'Dejarlo en el salón', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (2004, 2, 'ambas', 4, 'Si se apagan 4 lámparas LED de 30 W durante 3 horas, ¿cuánta energía se ahorra?', '4 × 30 W = 120 W. 120 W × 3 h ÷ 1000 = 0.36 kWh.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20040, 2004, 1, '0.36 kWh', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20041, 2004, 2, '3.6 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20042, 2004, 3, '12 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20043, 2004, 4, '360 kWh', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (2005, 2, 'ambas', 5, 'Por la mañana entra mucha luz del sol al salón. ¿Qué conviene hacer?', 'La luz natural es gratis. Si el salón se ve bien, la fila junto a la ventana puede ir apagada.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20050, 2005, 1, 'Encender todas las lámparas', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20051, 2005, 2, 'Apagar las lámparas junto a la ventana', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20052, 2005, 3, 'Cerrar las cortinas y encender las luces', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (20053, 2005, 4, 'Encender el proyector', 0);

-- Curso 3: Equipos y aire acondicionado
INSERT INTO cursos (id, titulo, descripcion, icono, nivel, duracion_minutos, activo) VALUES (3, 'Equipos y aire acondicionado', 'El modo de espera, las regletas y cómo usar el clima sin desperdiciar.', '🔌', 'intermedio', 14, 1);
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (301, 3, 1, 'El modo de espera', 'Equipos que gastan aunque parezcan apagados.', 5);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (301, 1, 'parrafo', NULL, 'Muchos equipos siguen gastando energía aunque se apaguen con el control: televisiones, proyectores, bocinas, impresoras y cargadores. Es el modo de espera.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (301, 2, 'dato', '¿Cuánto es?', 'El modo de espera puede representar entre 5 y 10 % de la energía de una casa.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (301, 3, 'lista', 'Señales de que un equipo está en espera', 'Tiene una luz encendida
Muestra un reloj en la pantalla
Se enciende con el control remoto');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (302, 3, 2, 'Regletas y desconectar', 'Apagar varios equipos de un solo golpe.', 4);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (302, 1, 'parrafo', NULL, 'Una regleta (multicontacto) con interruptor permite cortar la energía de varios equipos a la vez.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (302, 2, 'ejemplo', 'Aula de medios', 'Conecta computadoras, bocinas y proyector a regletas y apágalas el viernes. Así no gastan todo el fin de semana.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (302, 3, 'dato', 'Computadoras', 'Si no se usarán hasta el día siguiente, apágalas en lugar de suspenderlas.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (303, 3, 3, 'Aire acondicionado y ventiladores', 'De los equipos que más energía usan.', 5);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (303, 1, 'parrafo', NULL, 'El aire acondicionado (minisplit) es de los equipos que más energía usan en una escuela. Un ventilador de techo usa decenas de watts; un minisplit, más de mil.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (303, 2, 'lista', 'Para usarlo bien', 'Ponlo alrededor de 25 °C: cada grado más frío gasta más
Cierra puertas y ventanas mientras esté encendido
Mantén limpios los filtros
Apágalo al salir del salón');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (303, 3, 'ejemplo', 'Antes de encenderlo', 'Si hace poco calor, prueba primero con el ventilador y abre ventanas de lados opuestos para que corra el aire.');
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (3001, 3, 'ambas', 1, '¿Qué es el modo de espera (standby)?', 'Televisiones, proyectores, bocinas y cargadores siguen gastando mientras están conectados, aunque parezcan apagados.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30010, 3001, 1, 'La energía que usa un equipo apagado con el control pero aún conectado', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30011, 3001, 2, 'Un modo que hace que el equipo no gaste nada', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30012, 3001, 3, 'El tiempo que tarda en encender un equipo', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30013, 3001, 4, 'Una función del medidor de CFE', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (3002, 3, 'ambas', 2, '¿Qué parte del consumo de una casa puede ser el modo de espera?', 'Los equipos en espera pueden representar entre 5 y 10 % de la energía de una casa.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30020, 3002, 1, 'Entre 5 y 10 %', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30021, 3002, 2, 'Entre 50 y 60 %', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30022, 3002, 3, 'Más de 90 %', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30023, 3002, 4, 'Nada', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (3003, 3, 'ambas', 3, '¿Cuál es la mejor forma de que el aula de medios no gaste el fin de semana?', 'Apagar la regleta corta la energía de todos los equipos a la vez, incluido el modo de espera.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30030, 3003, 1, 'Dejar las computadoras suspendidas', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30031, 3003, 2, 'Apagar solo los monitores', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30032, 3003, 3, 'Apagar los equipos y la regleta (o desconectarlos) el viernes', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30033, 3003, 4, 'Bajar el brillo de las pantallas', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (3004, 3, 'ambas', 4, '¿A qué temperatura conviene poner el aire acondicionado?', 'Alrededor de 25 °C es cómodo y cada grado más frío hace que el equipo trabaje más y gaste más.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30040, 3004, 1, '18 °C', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30041, 3004, 2, 'Alrededor de 25 °C', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30042, 3004, 3, '16 °C', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30043, 3004, 4, 'La más baja posible', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (3005, 3, 'ambas', 5, 'Mientras el aire acondicionado está encendido, conviene…', 'Con puertas y ventanas abiertas el aire frío se escapa y el equipo trabaja de más.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30050, 3005, 1, 'Abrir las ventanas para que circule el aire', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30051, 3005, 2, 'Mantener puertas y ventanas cerradas', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30052, 3005, 3, 'Dejarlo encendido al salir para que el salón siga fresco', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (30053, 3005, 4, 'Taparle la salida de aire', 0);

-- Curso 4: Tu recibo de luz y las tarifas de CFE
INSERT INTO cursos (id, titulo, descripcion, icono, nivel, duracion_minutos, activo) VALUES (4, 'Tu recibo de luz y las tarifas de CFE', 'Tarifa DAC, la tarifa de la escuela, demanda contra consumo, factor de potencia y cómo calcular lo que se paga.', '🧾', 'avanzado', 22, 1);
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (401, 4, 1, 'Tarifas de las casas y la DAC', 'Por qué un hogar puede perder el subsidio.', 6);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (401, 1, 'parrafo', NULL, 'Las casas pagan con una tarifa doméstica que depende del clima de la localidad: de la 1 (clima templado) a la 1F (calor extremo). Mientras más calor hace, más energía se permite usar con subsidio.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (401, 2, 'lista', 'Límite de alto consumo (promedio mensual)', 'Tarifa 1: 250 kWh
Tarifa 1A: 300 kWh
Tarifa 1B: 400 kWh
Tarifa 1C: 850 kWh
Tarifas 1D, 1E y 1F: de 1,000 a 2,500 kWh');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (401, 3, 'dato', 'La tarifa DAC', 'Si el promedio mensual de los últimos 12 meses rebasa el límite, CFE pasa la casa a la tarifa Doméstica de Alto Consumo (DAC): sin subsidio y con cargo fijo.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (401, 4, 'ejemplo', 'Cómo sacar el promedio', 'El recibo de casa es bimestral. Suma los kWh de los últimos 6 recibos y divide entre 12. Si da 270 kWh y la casa tiene tarifa 1, ya rebasó el límite de 250 kWh.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (401, 5, 'parrafo', NULL, 'Para salir de DAC hay que bajar el consumo hasta que el promedio de 12 meses quede otra vez por debajo del límite. No es inmediato: toma varios meses.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (402, 4, 2, 'La tarifa de la escuela', 'PDBT, GDBT y por qué importa la demanda.', 6);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (402, 1, 'parrafo', NULL, 'Una escuela no paga tarifa doméstica. Su tarifa depende de la tensión a la que está conectada y de su demanda, es decir, de cuánta potencia usa al mismo tiempo.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (402, 2, 'lista', 'Tarifas comunes', 'PDBT: pequeña demanda en baja tensión, hasta 25 kW
GDBT: gran demanda en baja tensión, más de 25 kW
GDMTO y GDMTH: gran demanda en media tensión (escuelas grandes con transformador propio)');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (402, 3, 'dato', 'Demanda contra consumo', 'La demanda (kW) es el pico de potencia; el consumo (kWh) es la energía de todo el periodo. En las tarifas de gran demanda se cobran las dos cosas.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (402, 4, 'ejemplo', 'Bajar la demanda', 'Si los 10 minisplits se encienden a la vez a las 8:00, la demanda se dispara. Encenderlos de forma escalonada da el mismo fresco con un pico menor.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (403, 4, 3, 'Factor de potencia', 'Qué tan bien aprovecha la instalación la energía.', 5);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (403, 1, 'parrafo', NULL, 'El factor de potencia indica qué parte de la energía que entrega CFE se convierte en trabajo útil. Los motores, compresores y balastros viejos lo bajan.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (403, 2, 'dato', 'Cargo o bonificación', 'En las tarifas de gran demanda, CFE hace un cargo si el factor de potencia baja de 90 % y da una bonificación si es mayor. El valor aparece en el recibo.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (403, 3, 'lista', 'Cómo se mejora', 'Instalar un banco de capacitores (lo calcula un electricista)
Cambiar balastros y lámparas viejas por LED
Dar mantenimiento a motores, bombas y compresores');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (404, 4, 4, 'Calcula lo que se paga', 'De los kWh del medidor a pesos.', 5);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (404, 1, 'parrafo', NULL, 'Para estimar el costo de la energía se multiplica el consumo por el precio del kWh de la tarifa. Después se suma el IVA de 16 %. Algunas tarifas también tienen cargo fijo y cargo por demanda.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (404, 2, 'dato', 'La fórmula', 'Costo ≈ (kWh × precio por kWh + cargo fijo) × 1.16');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (404, 3, 'ejemplo', 'Con un precio de ejemplo', '1,200 kWh × $3.00 = $3,600. Con IVA: $3,600 × 1.16 = $4,176. El precio real cambia cada mes y por región: tómalo del recibo.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (404, 4, 'parrafo', NULL, 'Con las lecturas de EcoVolt puedes estimar el gasto de una semana o de un fin de semana y saber cuánto dinero se perdió por consumo fantasma.');
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (4001, 4, 'ambas', 1, 'En una casa con tarifa 1 (clima templado), ¿a partir de qué consumo promedio mensual CFE la pasa a la tarifa DAC?', 'En la tarifa 1 el límite de alto consumo es de 250 kWh al mes en promedio. Si se rebasa, la casa pasa a DAC y pierde el subsidio.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40010, 4001, 1, '150 kWh al mes', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40011, 4001, 2, '200 kWh al mes', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40012, 4001, 3, 'Más de 250 kWh al mes', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40013, 4001, 4, 'Más de 1,000 kWh al mes', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (4002, 4, 'ambas', 2, '¿Con qué consumo decide CFE si una casa entra a la tarifa DAC?', 'Se usa el promedio móvil de los últimos 12 meses. Por eso un solo recibo alto no basta, pero tampoco se sale de DAC de un mes para otro.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40020, 4002, 1, 'Con el recibo más alto del año', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40021, 4002, 2, 'Con el promedio mensual de los últimos 12 meses', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40022, 4002, 3, 'Con el consumo de diciembre', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40023, 4002, 4, 'Con el número de personas que viven ahí', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (4003, 4, 'ambas', 3, 'Una escuela conectada en baja tensión tiene una demanda máxima de 18 kW. ¿Qué tarifa le corresponde?', 'La PDBT es para servicios en baja tensión con demanda de hasta 25 kW. Arriba de 25 kW se usa la GDBT.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40030, 4003, 1, 'PDBT (pequeña demanda en baja tensión)', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40031, 4003, 2, 'GDBT (gran demanda en baja tensión)', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40032, 4003, 3, 'DAC (doméstica de alto consumo)', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40033, 4003, 4, 'Tarifa 1', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (4004, 4, 'ambas', 4, '¿Cuál es la diferencia entre demanda (kW) y consumo (kWh)?', 'La demanda mide el pico de potencia (kW), por ejemplo todos los minisplits encendidos a la vez. El consumo suma la energía usada en el periodo (kWh).');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40040, 4004, 1, 'Son lo mismo con distinto nombre', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40041, 4004, 2, 'La demanda es lo que se paga y el consumo es un impuesto', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40042, 4004, 3, 'El consumo es la potencia más alta y la demanda es la energía del mes', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40043, 4004, 4, 'La demanda es cuánta potencia se usa al mismo tiempo; el consumo es la energía usada en todo el periodo', 1);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (4005, 4, 'ambas', 5, 'En las tarifas de gran demanda, ¿qué pasa si el factor de potencia baja de 90 %?', 'Un factor de potencia bajo significa que la instalación usa la energía de forma poco eficiente: abajo de 90 % hay recargo y arriba hay bonificación.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40050, 4005, 1, 'CFE da una bonificación', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40051, 4005, 2, 'CFE cobra un cargo extra', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40052, 4005, 3, 'No pasa nada', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40053, 4005, 4, 'Se corta el servicio de inmediato', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (4006, 4, 'ambas', 6, 'Una escuela gastó 1,200 kWh y el precio de ejemplo es de $3.00 por kWh. Si se suma el IVA de 16 %, ¿cuánto se paga por la energía?', '1,200 kWh × $3.00 = $3,600. El IVA es 16 % de eso ($576), así que el total es $3,600 + $576 = $4,176.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40060, 4006, 1, '$3,600', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40061, 4006, 2, '$3,616', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40062, 4006, 3, '$4,176', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (40063, 4006, 4, '$4,800', 0);

-- Curso 5: Auditoría energética de la escuela
INSERT INTO cursos (id, titulo, descripcion, icono, nivel, duracion_minutos, activo) VALUES (5, 'Auditoría energética de la escuela', 'Haz el inventario de equipos, calcula consumo y costo, elige qué cambiar primero y cuándo se recupera la inversión.', '📊', 'avanzado', 24, 1);
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (501, 5, 1, 'Inventario de equipos', 'Saber qué hay conectado y cuánto tiempo funciona.', 6);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (501, 1, 'parrafo', NULL, 'Una auditoría energética empieza con un inventario: recorrer la escuela y anotar cada equipo con su potencia y el tiempo que se usa.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (501, 2, 'lista', 'Qué anotar de cada equipo', 'Área (por ejemplo, "Aula de medios")
Equipo y cantidad
Potencia en watts (viene en la etiqueta o en el manual)
Horas de uso al día y días de uso al mes');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (501, 3, 'dato', 'La fórmula del inventario', 'kWh al mes = cantidad × watts × horas al día × días al mes ÷ 1000');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (501, 4, 'ejemplo', 'Aula de medios', '10 computadoras de 150 W, 5 horas al día, 20 días: 10 × 150 × 5 × 20 ÷ 1000 = 150 kWh al mes.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (502, 5, 2, 'Dónde se va la energía', 'Los watts no lo son todo: también cuentan las horas.', 6);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (502, 1, 'parrafo', NULL, 'Con el inventario se ordenan los equipos de mayor a menor consumo en kWh. Un equipo de pocos watts encendido muchas horas puede gastar más que uno potente que casi no se usa.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (502, 2, 'ejemplo', 'Minisplit contra refrigerador', 'Minisplit de 1,200 W por 2 horas: 2.4 kWh al día. Refrigerador que gasta en promedio 150 W las 24 horas: 3.6 kWh al día.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (502, 3, 'dato', 'El fin de semana', 'De viernes 15:00 a lunes 7:00 pasan 64 horas. 120 W en espera durante ese tiempo son 7.68 kWh de consumo fantasma.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (502, 4, 'parrafo', NULL, 'Compara el total del inventario con lo que miden las lecturas de EcoVolt. Si las lecturas dan mucho más, hay equipos que no anotaste o que se quedan encendidos.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (503, 5, 3, 'Calcula el ahorro', 'Cuánto se deja de gastar con cada medida.', 6);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (503, 1, 'parrafo', NULL, 'El ahorro de un cambio es la diferencia de potencia multiplicada por el tiempo de uso. Para pasarlo a dinero se multiplica por el precio del kWh.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (503, 2, 'ejemplo', 'Cambio a LED', '20 tubos de 40 W cambiados por LED de 18 W ahorran 22 W cada uno. Con 8 horas al día y 200 días: 22 × 20 × 8 × 200 ÷ 1000 = 704 kWh al año.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (503, 3, 'dato', 'Porcentaje de ahorro', 'Ahorro % = (consumo anterior − consumo nuevo) ÷ consumo anterior × 100. De 1,250 a 1,000 kWh: 250 ÷ 1,250 × 100 = 20 %.');
INSERT INTO lecciones (id, curso_id, orden, titulo, resumen, duracion_minutos) VALUES (504, 5, 4, 'Qué hacer primero', 'Elegir medidas con la recuperación de la inversión.', 6);
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (504, 1, 'parrafo', NULL, 'No todas las medidas cuestan lo mismo. Las de hábitos (apagar, desconectar, programar) no cuestan y van primero. Las que requieren comprar equipo se comparan por su tiempo de recuperación.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (504, 2, 'dato', 'Tiempo de recuperación', 'Años = inversión ÷ ahorro en pesos por año. Un cambio de $6,000 que ahorra $2,000 al año se paga solo en 3 años.');
INSERT INTO leccion_bloques (leccion_id, orden, tipo, titulo, texto) VALUES (504, 3, 'lista', 'Orden recomendado', '1. Hábitos sin costo: apagar luces, regletas el viernes, suspensión de computadoras
2. Cambios baratos con recuperación corta: LED, temporizadores
3. Inversiones grandes: equipos de aire eficientes, capacitores
4. Medir de nuevo con EcoVolt para comprobar el ahorro');
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (5001, 5, 'ambas', 1, 'El aula de medios tiene 10 computadoras de 150 W que se usan 5 horas al día, 20 días al mes. ¿Cuánta energía gastan al mes?', '10 × 150 W × 5 h × 20 días = 150,000 Wh. Entre 1000: 150 kWh al mes.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50010, 5001, 1, '15 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50011, 5001, 2, '150 kWh', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50012, 5001, 3, '1,500 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50013, 5001, 4, '7.5 kWh', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (5002, 5, 'ambas', 2, 'Un minisplit de 1,200 W se usa 2 horas al día y un refrigerador que gasta en promedio 150 W está conectado las 24 horas. ¿Cuál gasta más energía al día?', 'Minisplit: 1,200 W × 2 h = 2.4 kWh. Refrigerador: 150 W × 24 h = 3.6 kWh. Importan los watts y también las horas.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50020, 5002, 1, 'El minisplit, porque tiene más watts', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50021, 5002, 2, 'Gastan lo mismo', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50022, 5002, 3, 'El refrigerador: 3.6 kWh contra 2.4 kWh', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50023, 5002, 4, 'No se puede saber sin el recibo', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (5003, 5, 'ambas', 3, 'Del viernes a las 15:00 al lunes a las 7:00 la escuela está cerrada (64 horas). Si los equipos en espera suman 120 W, ¿cuánto consumo fantasma hay?', '120 W × 64 h = 7,680 Wh = 7.68 kWh. Rebasa los 5 kWh con los que EcoVolt avisa de consumo fantasma.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50030, 5003, 1, '7.68 kWh', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50031, 5003, 2, '0.12 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50032, 5003, 3, '76.8 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50033, 5003, 4, '1.92 kWh', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (5004, 5, 'ambas', 4, 'Se cambian 20 tubos de 40 W por tubos LED de 18 W. Se usan 8 horas al día, 200 días al año. ¿Cuánto se ahorra al año?', 'Cada tubo ahorra 22 W. 22 W × 20 tubos × 8 h × 200 días = 704,000 Wh = 704 kWh al año.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50040, 5004, 1, '88 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50041, 5004, 2, '176 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50042, 5004, 3, '1,280 kWh', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50043, 5004, 4, '704 kWh', 1);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (5005, 5, 'ambas', 5, 'Un cambio cuesta $6,000 y ahorra $2,000 al año. ¿En cuánto tiempo se recupera la inversión?', 'Tiempo de recuperación = inversión ÷ ahorro anual = $6,000 ÷ $2,000 = 3 años.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50050, 5005, 1, '1 año', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50051, 5005, 2, '3 años', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50052, 5005, 3, '6 años', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50053, 5005, 4, 'Nunca se recupera', 0);
INSERT INTO preguntas (id, curso_id, momento, orden, enunciado, explicacion) VALUES (5006, 5, 'ambas', 6, 'En septiembre la escuela gastó 1,250 kWh y en octubre 1,000 kWh. ¿Cuánto bajó el consumo?', 'Bajó 250 kWh. Se divide entre el valor anterior: 250 ÷ 1,250 = 0.20, es decir 20 %.');
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50060, 5006, 1, '20 %', 1);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50061, 5006, 2, '25 %', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50062, 5006, 3, '250 %', 0);
INSERT INTO opciones (id, pregunta_id, orden, texto, correcta) VALUES (50063, 5006, 4, '12.5 %', 0);
