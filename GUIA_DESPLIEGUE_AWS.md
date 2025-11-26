# Guía Completa: Despliegue de Naval Clash en AWS EC2

## 📋 Tabla de Contenidos

1. [Preparación del Proyecto](#preparación-del-proyecto)
2. [Configuración de AWS](#configuración-de-aws)
3. [Construcción y Subida de la Imagen Docker](#construcción-y-subida-de-la-imagen-docker)
4. [Despliegue en EC2](#despliegue-en-ec2)
5. [Pruebas desde Diferentes Dispositivos](#pruebas-desde-diferentes-dispositivos)
6. [Solución de Problemas](#solución-de-problemas)

---

## 1. Preparación del Proyecto

### 1.1 Modificación del Código del Servidor

**Archivo**: `src/server/ServerMain.java`

Se modificó el servidor para que lea el puerto desde una variable de entorno, haciéndolo compatible con entornos cloud:

```java
public static void main(String[] args) {
    try {
        // Obtener el puerto desde la variable de entorno PORT (requerido por Cloud)
        String portEnv = System.getenv("PORT");
        int port = (portEnv != null) ? Integer.parseInt(portEnv) : 1099;

        // Configurar el hostname RMI para entornos containerizados/cloud
        String hostname = System.getenv("RMI_HOSTNAME");
        if (hostname != null && !hostname.isEmpty()) {
            System.setProperty("java.rmi.server.hostname", hostname);
        }

        // Crear un registro RMI en el puerto especificado
        Registry registry = LocateRegistry.createRegistry(port);

        // Crear una instancia del servicio de juego
        // IMPORTANTE: GameServiceImpl ahora usa un puerto fijo para exportar el objeto
        GameServiceImpl game = new GameServiceImpl();

        // Vincular la instancia del servicio con un nombre en el registro
        registry.rebind("Battleship", game);

        System.out.println("Servidor RMI listo en puerto " + port + "...");
    } catch (Exception e) {
        System.err.println("Error en el servidor: " + e.toString());
        e.printStackTrace();
    }
}
```

**Cambios realizados**:
- Lectura dinámica del puerto desde `PORT` environment variable
- Puerto por defecto: 1099 (para desarrollo local)
- Puerto en producción: 8080 (configurado en EC2)

### 1.2 Creación del archivo `pom.xml`

Se creó un archivo Maven para gestionar la compilación del proyecto:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.navalclash</groupId>
    <artifactId>naval-clash</artifactId>
    <version>1.0-SNAPSHOT</version>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <build>
        <sourceDirectory>src</sourceDirectory>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.5.0</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals>
                            <goal>shade</goal>
                        </goals>
                        <configuration>
                            <transformers>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                    <mainClass>server.ServerMain</mainClass>
                                </transformer>
                            </transformers>
                            <outputFile>target/app.jar</outputFile>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

### 1.3 Compilación del Proyecto

```bash
mvn clean package -DskipTests
```

Esto genera el archivo `target/app.jar` que contiene toda la aplicación.

### 1.4 Creación del Dockerfile

**Archivo**: `Dockerfile`

```dockerfile
FROM eclipse-temurin:17-jdk
COPY target/app.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Explicación**:
- Base image: `eclipse-temurin:17-jdk` (JDK 17 oficial)
- Copia el JAR compilado al contenedor
- Define el comando de inicio

---

## 2. Configuración de AWS

### 2.1 Instalación de AWS CLI

```bash
sudo snap install aws-cli --classic
```

### 2.2 Configuración de Credenciales

```bash
aws configure
```

**Datos requeridos**:
- **AWS Access Key ID**: Obtenido desde la consola de AWS IAM
- **AWS Secret Access Key**: Obtenido junto con el Access Key
- **Default region**: `us-east-1`
- **Default output format**: `json`

**Cómo obtener las credenciales**:
1. Ir a [AWS IAM Console](https://console.aws.amazon.com/iam/home#/security_credentials)
2. Expandir "Access keys"
3. Clic en "Create access key"
4. Copiar ambas claves

### 2.3 Creación del Repositorio ECR

```bash
aws ecr create-repository --repository-name naval-clash-server --region us-east-1
```

**Resultado**:
- Repository URI: `310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server`

---

## 3. Construcción y Subida de la Imagen Docker

### 3.1 Autenticación en ECR

```bash
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin 310754794219.dkr.ecr.us-east-1.amazonaws.com
```

### 3.2 Construcción de la Imagen para ARM64

**Importante**: La instancia EC2 usa arquitectura ARM64, por lo que la imagen debe compilarse para esa plataforma.

```bash
docker buildx build --platform linux/arm64 -t 310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server:latest --push .
```

**Nota**: Si no tienes `buildx` habilitado:
```bash
docker buildx create --use
```

---

## 4. Despliegue en EC2

### 4.1 Creación de Key Pair

```bash
aws ec2 create-key-pair --key-name naval-clash-key --query 'KeyMaterial' --output text > naval-clash-key.pem
chmod 400 naval-clash-key.pem
```

### 4.2 Creación del Security Group

```bash
# Crear el grupo
aws ec2 create-security-group --group-name naval-clash-sg --description "Security group for Naval Clash server" --region us-east-1

# Permitir SSH (puerto 22)
aws ec2 authorize-security-group-ingress --group-id sg-005f84a13add33d59 --protocol tcp --port 22 --cidr 0.0.0.0/0 --region us-east-1

# Permitir RMI (puerto 8080 - Registry)
aws ec2 authorize-security-group-ingress --group-id sg-005f84a13add33d59 --protocol tcp --port 8080 --cidr 0.0.0.0/0 --region us-east-1

# Permitir RMI Object Port (puerto 8081 - Comunicación de objetos)
aws ec2 authorize-security-group-ingress --group-id sg-005f84a13add33d59 --protocol tcp --port 8081 --cidr 0.0.0.0/0 --region us-east-1
```

### 4.3 Búsqueda de AMI Compatible

```bash
# Buscar la última AMI de Ubuntu 22.04 ARM64
aws ec2 describe-images --owners 099720109477 --filters "Name=name,Values=ubuntu/images/hvm-ssd/ubuntu-jammy-22.04-arm64-server-*" "Name=state,Values=available" --query "Images | sort_by(@, &CreationDate) | [-1].ImageId" --output text --region us-east-1
```

**Resultado**: `ami-0a105b59f5c9471cb`

### 4.4 Lanzamiento de la Instancia EC2

```bash
aws ec2 run-instances \
  --image-id ami-0a105b59f5c9471cb \
  --count 1 \
  --instance-type t4g.micro \
  --key-name naval-clash-key \
  --security-group-ids sg-005f84a13add33d59 \
  --region us-east-1 \
  --tag-specifications 'ResourceType=instance,Tags=[{Key=Name,Value=naval-clash-server}]'
```

**Instancia creada**: `i-05f7111f5fa97f766`

### 4.5 Esperar a que la Instancia Esté Lista

```bash
aws ec2 wait instance-running --instance-ids i-05f7111f5fa97f766 --region us-east-1
```

### 4.6 Obtener la IP Pública

```bash
aws ec2 describe-instances --instance-ids i-05f7111f5fa97f766 --query 'Reservations[0].Instances[0].PublicIpAddress' --output text --region us-east-1
```

**IP obtenida**: `3.236.145.102`

### 4.7 Script de Despliegue en EC2

**Archivo**: `deploy-ec2.sh`

```bash
#!/bin/bash
set -e

echo "Installing Docker..."
sudo apt-get update
sudo apt-get install -y docker.io
sudo systemctl start docker
sudo systemctl enable docker

echo "Installing AWS CLI..."
sudo apt-get install -y awscli

echo "Configuring AWS credentials..."
mkdir -p ~/.aws
cat > ~/.aws/credentials << 'EOF'
[default]
aws_access_key_id = YOUR_ACCESS_KEY_ID
aws_secret_access_key = YOUR_SECRET_ACCESS_KEY
EOF

cat > ~/.aws/config << 'EOF'
[default]
region = us-east-1
output = json
EOF

echo "Logging into ECR..."
aws ecr get-login-password --region us-east-1 | sudo docker login --username AWS --password-stdin 310754794219.dkr.ecr.us-east-1.amazonaws.com

echo "Pulling Docker image..."
sudo docker pull 310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server:latest

echo "Running container..."
sudo docker run -d \
  -p 8080:8080 \
  -p 8081:8081 \
  -e PORT=8080 \
  -e RMI_HOSTNAME=3.236.145.102 \
  -e RMI_OBJECT_PORT=8081 \
  --name naval-clash-server \
  310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server:latest

echo "Deployment complete!"
echo "Server is running on port 8080"
sudo docker logs naval-clash-server
```

### 4.8 Copiar y Ejecutar el Script

```bash
# Copiar el script a EC2
scp -i naval-clash-key.pem -o StrictHostKeyChecking=no deploy-ec2.sh ubuntu@3.236.145.102:~/

# Ejecutar el script
ssh -i naval-clash-key.pem -o StrictHostKeyChecking=no ubuntu@3.236.145.102 'bash ~/deploy-ec2.sh'
```

### 4.9 Verificación

```bash
ssh -i naval-clash-key.pem ubuntu@3.236.145.102 'sudo docker logs naval-clash-server'
```

**Salida esperada**:
```
Servidor RMI listo en puerto 8080...
```

---

## 5. Pruebas desde Diferentes Dispositivos




### 5.2 Compilación del Cliente

Si usas un IDE (IntelliJ, Eclipse, NetBeans):
1. Abre el proyecto
2. Ejecuta `ClientMain.java`

Si usas la línea de comandos:
```bash
# Compilar
javac -d out src/client/*.java src/common/*.java

# Ejecutar
java -cp out client.ClientMain
```

### 5.3 Prueba desde Windows

**Opción 1: Usando el JAR del cliente**

1. Crea un JAR ejecutable del cliente (similar al servidor)
2. Copia el JAR a la máquina Windows
3. Ejecuta:
```cmd
java -jar naval-clash-client.jar
```

**Opción 2: Desde el código fuente**

1. Instala Java JDK 17 en Windows
2. Copia la carpeta `src` a Windows
3. Abre CMD en la carpeta del proyecto:
```cmd
javac -d out src\client\*.java src\common\*.java
java -cp out client.ClientMain
```

4. Cuando te pida la IP del servidor, ingresa: `3.236.145.102`

### 5.4 Prueba desde macOS

```bash
# Compilar
javac -d out src/client/*.java src/common/*.java

# Ejecutar
java -cp out client.ClientMain
```

Ingresa `3.236.145.102` cuando te pida la dirección del servidor.

### 5.5 Prueba desde Linux (Otra Máquina)

```bash
# Compilar
javac -d out src/client/*.java src/common/*.java

# Ejecutar
java -cp out client.ClientMain
```

### 5.6 Prueba desde Android (Avanzado)

Para probar desde Android necesitarías:
1. Crear una aplicación Android que implemente el cliente RMI
2. Usar una biblioteca compatible con Android para RMI (o migrar a REST/WebSocket)

**Nota**: RMI no es nativamente compatible con Android. Se recomienda crear una API REST si necesitas soporte móvil.

### 5.7 Verificación de Conectividad

Antes de ejecutar el cliente, verifica que puedes alcanzar el servidor:

**Desde Windows (CMD)**:
```cmd
telnet 3.236.145.102 8080
```

**Desde Linux/macOS**:
```bash
nc -zv 3.236.145.102 8080
```

**Salida esperada**:
```
Connection to 3.236.145.102 8080 port [tcp/*] succeeded!
```

---

## 6. Solución de Problemas

### 6.1 El cliente no puede conectarse

**Problema**: `java.rmi.ConnectException: Connection refused`

**Soluciones**:

1. **Verificar que el servidor está ejecutándose**:
```bash
ssh -i naval-clash-key.pem ubuntu@3.236.145.102 'sudo docker ps'
```

2. **Verificar los logs del servidor**:
```bash
ssh -i naval-clash-key.pem ubuntu@3.236.145.102 'sudo docker logs naval-clash-server'
```

3. **Verificar el Security Group**:
```bash
aws ec2 describe-security-groups --group-ids sg-005f84a13add33d59 --region us-east-1
```

Asegúrate de que el puerto 8080 esté abierto.

4. **Configurar el hostname RMI** (si persiste el problema):

Modificar `ServerMain.java`:
```java
System.setProperty("java.rmi.server.hostname", "3.236.145.102");
```

Recompilar, reconstruir la imagen y redesplegar.

### 6.2 Error de arquitectura (exec format error)

**Problema**: `exec /opt/java/openjdk/bin/java: exec format error`

**Causa**: La imagen Docker fue construida para x86_64 pero la instancia es ARM64.

**Solución**: Reconstruir la imagen para ARM64:
```bash
docker buildx build --platform linux/arm64 -t 310754794219.dkr.ecr.us-east-1.amazonaws.com/naval-clash-server:latest --push .
```

### 6.3 Problemas con puertos dinámicos de RMI

**Problema**: El cliente se conecta pero falla al invocar métodos remotos.

**Causa**: RMI usa puertos dinámicos para la comunicación de objetos.

**Soluciones**:

1. **Usar un túnel SSH**:
```bash
ssh -i naval-clash-key.pem -L 8080:localhost:8080 ubuntu@3.236.145.102
```

Luego conectar el cliente a `localhost:8080`.

2. **Configurar puertos fijos en RMI** (requiere modificación del código):
```java
UnicastRemoteObject.exportObject(game, 8080);
```

### 6.4 Reiniciar el servidor

```bash
ssh -i naval-clash-key.pem ubuntu@3.236.145.102 'sudo docker restart naval-clash-server'
```

### 6.5 Ver logs en tiempo real

```bash
ssh -i naval-clash-key.pem ubuntu@3.236.145.102 'sudo docker logs -f naval-clash-server'
```

---

## 📊 Resumen de Recursos Creados

| Recurso | ID/Nombre | Descripción |
|---------|-----------|-------------|
| ECR Repository | `naval-clash-server` | Almacena la imagen Docker |
| EC2 Instance | `i-05f7111f5fa97f766` | Servidor donde corre la aplicación |
| Security Group | `sg-005f84a13add33d59` | Firewall para la instancia |
| Key Pair | `naval-clash-key` | Clave SSH para acceder a EC2 |
| IP Pública | `3.236.145.102` | Dirección para conectarse |

---

## 💡 Consejos Adicionales

### Para Desarrollo
- Usa `localhost:1099` para pruebas locales
- El servidor local no requiere Docker

### Para Producción
- Considera usar un Elastic IP para mantener la IP fija
- Implementa un sistema de logs centralizado (CloudWatch)
- Configura backups automáticos de la instancia
- Usa un Load Balancer si necesitas escalar

### Para Reducir Costos
- Detén la instancia cuando no la uses:
```bash
aws ec2 stop-instances --instance-ids i-05f7111f5fa97f766 --region us-east-1
```

- Inicia la instancia cuando la necesites:
```bash
aws ec2 start-instances --instance-ids i-05f7111f5fa97f766 --region us-east-1
```

---

## 🎮 Flujo de Juego Completo

1. **Servidor**: Ejecutándose en `3.236.145.102:8080`
2. **Jugador 1**: Ejecuta el cliente desde su PC, ingresa la IP del servidor
3. **Jugador 2**: Ejecuta el cliente desde otra PC/dispositivo, ingresa la misma IP
4. Ambos jugadores colocan sus barcos automáticamente
5. El juego comienza cuando ambos están listos
6. Los jugadores se turnan para atacar
7. El juego termina cuando todos los barcos de un jugador son hundidos

---

## 📞 Contacto y Soporte

Si encuentras problemas:
1. Revisa la sección de [Solución de Problemas](#solución-de-problemas)
2. Verifica los logs del servidor
3. Asegúrate de que el Security Group permite el tráfico en el puerto 8080

---

**Fecha de creación**: 26 de noviembre de 2025  
**Versión**: 1.0  
**Autor**: Deployment Assistant
