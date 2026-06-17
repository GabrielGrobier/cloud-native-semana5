# IDaaS + S3 Integration Example

Este proyecto es una demostración completa de cómo integrar un backend **Spring Boot** con
un servicio de almacenamiento **Amazon S3** y proteger sus endpoints utilizando
**IDaaS** (Azure AD B2C) y un **API Manager**. Se creó en el contexto de la
guía de aprendizaje proporcionada en el documento adjunto, que describe los
conceptos de IDaaS, autenticación federada, API Gateway y las mejores
prácticas de seguridad en sistemas cloud‐native. A continuación se explica
cómo se refleja ese contenido en la estructura del proyecto, las tecnologías
utilizadas y el pipeline de CI/CD.

## Descripción general

1. **Backend Spring Boot securitizado**. Se utiliza **Spring Security** como
   servidor de recursos (*resource server*) para validar tokens JWT emitidos por
   un proveedor de identidades. Según la guía, la aplicación debe
   configurarse con la propiedad `spring.security.oauth2.resourceserver.jwt.issuer-uri`.
   Esta propiedad apunta al *issuer* del IDaaS y permite que Spring se
   auto‑configure y obtenga automáticamente la clave pública del proveedor
   para validar los tokens【486073495013005†L292-L299】.

2. **Integración con Amazon S3**. El servicio `S3Service` encapsula el
   acceso al bucket de S3 utilizando el SDK de AWS. Para listar los
   objetos, se construye un `ListObjectsV2Request` con el nombre del bucket y
   se invoca el método `listObjectsV2`, que devuelve un `ListObjectsV2Result`【627979393046735†L298-L306】.
   Luego se transforma en una lista de nombres de archivo. El controlador
   `S3Controller` expone el endpoint `/s3/files`, el cual está protegido
   mediante JWT y devuelve la lista de archivos. 

3. **CI/CD y despliegue**. El pipeline de GitHub Actions compila el
   proyecto con Maven, construye una imagen Docker, la publica en
   Docker Hub y despliega a una instancia EC2 usando `docker compose`.
   Durante el despliegue se genera dinámicamente un `application.yml`
   con las credenciales de AWS y los datos del IDaaS (issuer y audience),
   tal como recomienda la guía de aprendizaje.

## Estructura del proyecto

```
idass-s3-project/
├── pom.xml                      # Descriptores de dependencias y build de Maven
├── Dockerfile                  # Construcción de la imagen Docker multi‑stage
├── docker-compose.yml          # Definición del servicio para desplegar en EC2
├── .github/workflows/ci-cd.yml # Pipeline de CI/CD con GitHub Actions
├── src/main/java/com/example/idasss3/
│   ├── S3IntegrationApplication.java   # Clase principal de Spring Boot
│   ├── config/SecurityConfig.java      # Configuración de seguridad JWT
│   ├── service/S3Service.java          # Lógica de acceso a S3
│   └── controller/S3Controller.java    # Endpoints REST protegidos
├── src/main/resources/
│   └── application.properties          # Propiedades por defecto de la aplicación
└── README.md                 # Este archivo
```

### Dependencias clave

- **spring-boot-starter-web** para crear los endpoints REST.
- **spring-boot-starter-security** y **spring-boot-starter-oauth2-resource-server** para
  habilitar la aplicación como *resource server* que valida JWT. La
  validación se configura mediante `issuer-uri`, según la guía【486073495013005†L292-L299】.
- **aws-java-sdk-s3** para conectarse a Amazon S3.
- **spring-boot-starter-actuator** para exponer el endpoint `/actuator/health` sin
  autenticación, usado por el API Manager o el servicio de orquestación.

## Configuración de seguridad

La clase `SecurityConfig` define un `SecurityFilterChain` que exige
autenticación JWT para todas las rutas salvo `/actuator/health`. La
autenticación se delega a Spring, que consulta el *issuer* configurado en
`application.properties` y valida la firma y el *issuer* del token【486073495013005†L292-L299】. El endpoint `/s3/files` queda protegido: cualquier cliente debe enviar un
encabezado `Authorization: Bearer <token>` con un JWT emitido por Azure AD B2C
u otro IDaaS compatible.

## Integración con S3

El servicio `S3Service` inicializa un cliente S3 utilizando las credenciales
AWS, la región y el nombre del bucket definidos en `application.properties` o
en un archivo `application.yml` generado en la etapa de despliegue. Para
listar los objetos se emplea la operación `listObjectsV2`, tal como
recomienda la documentación de AWS【627979393046735†L298-L306】. El controlador expone
este servicio mediante `GET /s3/files`. Esta ruta devuelve un JSON con
los nombres de los objetos presentes en el bucket configurado.

## Ejecución local

Para probar localmente necesitas JDK 17 y Maven. También se requiere una
cuenta AWS y un bucket de S3. Crea un token de Azure AD B2C o de tu
proveedor IDaaS para autenticar las peticiones.

1. Clona este repositorio y entra en el directorio.

2. Configura tus credenciales AWS en el perfil por defecto de AWS
   (`~/.aws/credentials`) o bien exporta las variables de entorno.

   Ejemplo usando el perfil por defecto:

   ```ini
   [default]
   aws_access_key_id = ASIAQ55U6SPHPW46LIK7
   aws_secret_access_key = SsHLafvpR9ibyyh0QVZTer5SRzmabiONLFycb/l/
   aws_session_token = IQoJb3JpZ2luX2VjELz//////////wEaCXVzLXdlc3QtMiJGMEQCIB++GkF8Q8+2DxkFnzaTb+zkpfg/BrUDgb4Bl+MmKJXOAiBCKb3KJzEMk2GZ74yD76NS4GndIteOuMD0N617KVT72CrBAgiF//////////8BEAAaDDA2NDI2NzEyOTgwNiIMTC4mY05tBNgf6Uf0KpUC/pydUpnX3NPmc3GpAqgogBEMQxx0BNUsnARh4fXSh0l3D+2e6oDy4Kd2FVMmZ6dtBj/gtUoIyyXpOUY9Vpujm+fUgfCQiumQhhJ5Pj67D90YbRayZHKpUPrRTdhfSzH2Wtnk2uHpvEeDCjrktn37Vait5DLWFuVQpMrzc0ZYT/Y9jUSggGuXpdsgCvSYwbLFQOf51d/3STSUBuqCn8dvJCyrKXOUK9AsPbAoz4hT+8MuqC3B0LXBXsew3XQOLCBFZO04OVxIbife87CAJdxxEPmVUDccPvMVD+OwHHCJTPwHmNltBN67+us7Is8lWohN36kRRiAhUUg9QG88zENbQ7/2x+ElFPS/GC/41ypHfemjgxnyIjDBq8jRBjqeAfjYtc6qaWFMha2+9VFLdZZKKi48eZ1B+IwgIZTb8lew47icHASInpeCvI4l6r9znZkqjAZCj1dzsS61sgjveuHEDGnNDblS9xB4gFbk4kQI+v+8AcO/uv8wLAaHhQXAqjQzbARK4qefvYUzCkGJh6Of7yzh/fNWDQV7qoE924f6IknOJcloUg9eXG4HxMLVtLJWhY0c8gmKEj6GUoIi
   ```

   También puedes usar variables de entorno si prefieres:

   ```bash
   export AWS_ACCESS_KEY_ID=<tu-access-key>
   export AWS_SECRET_ACCESS_KEY=<tu-secret-key>
   export AWS_SESSION_TOKEN=<tu-session-token>
   export AWS_REGION=<tu-región>
   export AWS_S3_BUCKET_NAME=<tu-bucket>
   export SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=<issuer-url>
   export SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_AUDIENCE=<client-id>
   ```

3. Compila y ejecuta con Maven:

   ```bash
   mvn spring-boot:run
   ```

4. Obtén un JWT válido de tu IDaaS (Azure AD B2C) y realiza una petición:

   ```bash
   curl -H "Authorization: Bearer <tu-token>" http://localhost:8080/s3/files
   ```

Se recibirá un arreglo JSON con los nombres de los objetos almacenados en S3.

## Dockerización

El archivo `Dockerfile` utiliza un build de múltiples etapas: primero
construye el JAR usando Maven y luego lo empaqueta en una imagen JRE de
`eclipse-temurin:17`. La imagen expone el puerto `8080` y lee la
configuración de un archivo `application.yml` si se ubica en
`/app/config/` (ver sección despliegue). Para construir y ejecutar la
imagen de forma local:

```bash
docker build -t idass-s3-local .
docker run -p 8080:8080 \
  -e AWS_ACCESS_KEY_ID=$AWS_ACCESS_KEY_ID \
  -e AWS_SECRET_ACCESS_KEY=$AWS_SECRET_ACCESS_KEY \
  -e AWS_REGION=$AWS_REGION \
  -e AWS_S3_BUCKET_NAME=$AWS_S3_BUCKET_NAME \
  -e SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=$SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI \
  -e SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_AUDIENCE=$SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_AUDIENCE \
  idass-s3-local
```

## CI/CD y despliegue

El workflow en `.github/workflows/ci-cd.yml` automatiza la construcción y
despliegue:

1. **Compilación y empaquetado**. Se utiliza Maven para compilar el
   proyecto y generar el JAR.
2. **Construcción de imagen**. Se construye una imagen Docker etiquetada
   con el SHA del commit y se publica en Docker Hub usando las
   credenciales almacenadas en los secretos `DOCKERHUB_USERNAME` y
   `DOCKERHUB_TOKEN`.
3. **Generación dinámica de `application.yml`**. Según lo indicado en la guía,
   la pipeline crea un archivo `application.yml` con las credenciales de
   AWS y las propiedades del IDaaS (issuer y audience). Estos valores se
   recuperan de los secretos configurados en el repositorio.
4. **Copia de archivos al EC2**. Se usan acciones de SCP para subir
   `docker-compose.yml` y el `application.yml` a un directorio de la instancia
   EC2. Esta instancia deberá tener Docker y Docker Compose instalados.
5. **Despliegue remoto**. A través de SSH se ejecutan comandos para
   actualizar la imagen (con `docker pull`), derribar la versión anterior y
   levantar la nueva usando `docker compose up -d`. La variable `IMAGE_NAME` se
   utiliza para indicar qué imagen debe correr.

Para que este pipeline funcione debes configurar los siguientes secretos
en tu repositorio de GitHub:

- `DOCKERHUB_USERNAME` y `DOCKERHUB_TOKEN`: credenciales para publicar la
  imagen en Docker Hub.
- `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION` y
  `AWS_S3_BUCKET_NAME`: credenciales y datos de tu bucket.
- `ISSUER_URI` y `AUDIENCE`: valores del issuer y audiencia proporcionados
  por tu IDaaS. Estos se insertan en `application.yml` para la validación
  de JWT【486073495013005†L292-L299】.
- `EC2_HOST`, `EC2_USER`, `EC2_PORT` y `EC2_SSH_KEY`: datos de conexión a la instancia EC2.

La ruta de despliegue remota está fijada a `/home/idass-s3-project`, por lo que
no se requiere un secreto adicional para el directorio de destino.

## Relación con la guía de aprendizaje

La guía de aprendizaje adjunta explica la arquitectura completa de un
ecosistema con **API Manager**, **IDaaS** y un **backend**. En esta
implementación se sigue esa arquitectura al securitizar los endpoints con
Spring Security y JWT, configurando la propiedad `issuer-uri` para que
Spring valide de forma automática el *issuer* y descubra las claves del
proveedor【486073495013005†L292-L299】. Además, se ha creado un paso específico
en la pipeline para generar un archivo `application.yml` con las
configuraciones de AWS y del IDaaS, tal y como se menciona en la guía.
Finalmente, la implementación del servicio S3 y del controlador
demuestra la integración con un servicio de terceros siguiendo las
recomendaciones oficiales de AWS para listar objetos【627979393046735†L298-L306】.

---

Con este proyecto dispones de un ejemplo funcional que ilustra cómo
proteger APIs con un IDaaS, integrarlas con servicios de AWS, y automatizar
su despliegue mediante Docker y GitHub Actions. Puedes utilizarlo como
punto de partida para proyectos más complejos o adaptarlo a tus propios
requisitos.
