# **Gestor de Alquileres de Vehículos**

## Sistema integral en Java para la gestión automatizada de flotas de vehículos, clientes, contratos de arrendamiento y tarifas dinámicas.

# **Descripción General**

El **Gestor de  Alquileres de Vehículos** es una solución basada en Java orientada al control eficiente de vehiculos, reservas y estructuras de precios adaptativos. Ofrece compatibilidad con varias interfaces de usuario, soporte para almacenamiento que persiste en formatos JSON y SQLite, y capacidades de filtrado mediante el uso de Java Streams.

# **Características Principales**

* **Gestión de multiples vehiculos:**Categorización y administración de Turismos, Motocicletas y Vehículos Industriales.  
* **Clasificación por Gama:**Clasificado por niveles de servicio: Normal, Superior y Especial.  
* **Cálculo Dinámico de Tarifas:** Algoritmos de precios personalizados según el perfil del cliente y la temporada (Tarifa Normal, Cliente Frecuente, Temporada Alta y Ofertón).  
* **Factoría de Objetos:** Deserialización y creación dinámica de instancias desde JSON utilizando el patrón Factory en FactoriaVehiculos.  
* **Persistencia Doble:**Lectura y escritura segura en UTF-8 mediante archivos JSON y base de datos relacional SQLite.  
* **Interfaz Dual:**Ejecución por consola interactiva mediante GestorAlquileresApp o mediante interfaz gráfica (GUI) con  GestorAlquileresSwingApp.

# **Arquitectura del Proyecto**

El proyecto sigue los principios de diseño orientado a objetos (SOLID), separando claramente la capa de presentación, la lógica de negocio, las estrategias de tarificación y la persistencia de datos.

## **Clases y Módulos Fundamentales**

| Clase / Componente | Descripción |
| :---- | :---- |
| GestorAlquileresApp | Núcleo principal y punto de entrada para consola. Administra el catálogo de vehículos, registros de clientes y flujos de reserva. |
| CalculadorPrecioClienteFrecuente | Estrategia de tarificación con descuento progresivo (20% en los 3 primeros días y 40% adicional posteriormente). |
| FactoriaVehiculos | Factoría para deserializar datos JSON e instanciar objetos de tipo Turismo, Motocicleta o VehiculoIndustrial. |
| PoliticasDePrecios | Enumeración de esquemas tarifarios aplicables (Normal,  TemporadaAlta, ClienteFrecuente y Oferton). |
| Categoria | Enumeración de gamas de servicio (NORMAL, ESPECIAL y SUPERIOR). |

# **Políticas de Precios**

El cálculo de tarifas se ajusta al tipo de vehículo y la duración de la reserva. Por ejemplo, en una Motocicleta, el precio base por día varía según la categoría elegida:

**\-Categoría NORMAL:** \20€ / día.  
**\-Categoría ESPECIAL:** \40€ / día.  
**\-Categoría SUPERIOR:** \60€ / día.

Para clientes recurrentes, la  clase CalculadorPrecioClienteFrecuente evalúa si el usuario supera el numero de alquileres previos y aplica una tarifa bonificada automática.

# **Requisitos e Instalación**

## **Entorno Requerido**

* Java Development Kit (JDK) 8 o superior.  
* Biblioteca org.json para procesamiento de objetos JSON.  
* Controlador sqlite-jdbc para soporte de base de datos relacional (opcional).

## **Compilación y Ejecución**

Compilar y ejecutar las pruebas desde la raíz del proyecto (`telematica-2627-p3-main`):

```powershell
# Con Maven (si está en el PATH):
mvn clean test

# O compilando directamente con javac (PowerShell en Windows):
javac -encoding UTF-8 -cp "$HOME\.m2\repository\org\json\json\20230227\json-20230227.jar;$HOME\.m2\repository\org\xerial\sqlite-jdbc\3.41.2.2\sqlite-jdbc-3.41.2.2.jar" -d target/classes src/main/java/pit2027/*.java
```

Ejecutar la interfaz en modo consola (o pulsar **Run** sobre `GestorAlquileresApp` en VS Code):

```powershell
java -cp "target/classes;$HOME\.m2\repository\org\json\json\20230227\json-20230227.jar;$HOME\.m2\repository\org\xerial\sqlite-jdbc\3.41.2.2\sqlite-jdbc-3.41.2.2.jar" pit2027.GestorAlquileresApp
```

Ejecutar la interfaz gráfica Swing (o pulsar **Run** sobre `GestorAlquileresSwingApp` en VS Code):

```powershell
java -cp "target/classes;$HOME\.m2\repository\org\json\json\20230227\json-20230227.jar;$HOME\.m2\repository\org\xerial\sqlite-jdbc\3.41.2.2\sqlite-jdbc-3.41.2.2.jar" pit2027.GestorAlquileresSwingApp
```

# **Estado de Auditoría y Pruebas**

El sistema ha superado con éxito el  conjunto dinámico de pruebas unitarias y de integración:

**\-Pruebas:** 65/65  tests pasados correctamente  
**\-Pruebas de Persistencia:** Cobertura de lectura y escritura JSON (UTF-8) y consultas en SQLite  
**\-Consultas e Informes:** Filtros dinámicos e informes  agregados mediante Java Streams  
**\-Control de calidad:** Testeos a mano para comprobar todas las funciones