# Sistema de Ventas Distribuido con Microservicios

Este proyecto implementa un sistema de ventas distribuido utilizando microservicios desarrollados con Spring Boot. El sistema gestiona transacciones en múltiples bases de datos: el almacén (warehouse) en MySQL, las ventas (sales) y la contabilidad (accounting) en PostgreSQL. Incluye transacciones compensatorias (rollback o reversa) para manejar fallos, como el caso de prueba que falla cuando el monto es 0.99 en el microservicio de contabilidad.

El repositorio contiene los siguientes microservicios:

- **discovery**: Servidor de descubrimiento de servicios (Eureka).
- **gateway**: Puerta de enlace para enrutar solicitudes.
- **warehouse**: Microservicio para gestionar el inventario y stock (MySQL).
- **sales**: Microservicio para orquestar ventas y coordinar transacciones (PostgreSQL).
- **accounting**: Microservicio para registrar asientos contables (PostgreSQL).

## Requisitos Previos

- **Docker**: Para ejecutar los contenedores de MySQL y PostgreSQL.
- **Java 17**: Para ejecutar los microservicios Spring Boot.
- **Maven**: Para compilar y ejecutar los servicios.
- **Postman o similar**: Para probar los endpoints de la API.
- **Cliente MySQL**: Para conectarse a la base de datos de warehouse (ejemplo: `mysql` en línea de comandos).
- **Cliente PostgreSQL**: Para conectarse a las bases de datos de sales y accounting (ejemplo: `psql`).

Instala los requisitos previos (ejemplo para Ubuntu):

```bash
# Instalar Docker
sudo apt-get update
sudo apt-get install -y docker.io

# Instalar Java 17 y Maven
sudo apt-get install -y openjdk-17-jdk maven
```

## Clonado del Proyecto

1. **Clona el repositorio**:

   ```bash
   git clone https://github.com/tu-usuario/microservicios-ventas.git
   cd microservicios-ventas
   ```

   (Reemplaza `tu-usuario` con tu usuario de GitHub y el nombre del repositorio correspondiente).

2. **Verifica la estructura**: El proyecto debe contener los directorios: `discovery`, `gateway`, `warehouse`, `sales`, `accounting`. Cada uno es un proyecto Maven independiente.

## Compilación y Ejecución de los Microservicios

Cada microservicio se compila y ejecuta de forma independiente. Los puertos son asignados aleatoriamente (`server.port=0` en `application.properties`), excepto el gateway que usa el puerto 8080. Verifica los puertos asignados en el dashboard de Eureka (`http://localhost:8761`) después de iniciar los servicios.

1. **Compilar todos los microservicios** (opcional, para preparar):

   ```bash
   # Desde la raíz del proyecto
   mvn clean install
   ```

   (Esto compila todos los submódulos si está configurado como proyecto multi-módulo; de lo contrario, compila cada microservicio por separado).

2. **Ejecutar cada microservicio** (abre terminales separadas para cada uno):

   - **Discovery (Eureka Server)**:

     ```bash
     cd discovery
     mvn clean install
     mvn spring-boot:run
     ```

     - Accede al dashboard en `http://localhost:8761` para verificar el registro de servicios.

   - **Gateway**:

     ```bash
     cd gateway
     mvn clean install
     mvn spring-boot:run
     ```

     - Se ejecuta en `http://localhost:8080`. Enruta solicitudes a los otros microservicios.

   - **Warehouse**:

     ```bash
     cd warehouse
     mvn clean install
     mvn spring-boot:run
     ```

     - Se registra en Eureka. Maneja el inventario en MySQL.

   - **Sales**:

     ```bash
     cd sales
     mvn clean install
     mvn spring-boot:run
     ```

     - Se registra en Eureka. Orquesta las ventas.

   - **Accounting**:

     ```bash
     cd accounting
     mvn clean install
     mvn spring-boot:run
     ```

     - Se registra en Eureka. Registra asientos contables.

3. **Verificar ejecución**:

   - Accede a Eureka (`http://localhost:8761`) y confirma que `GATEWAY`, `WAREHOUSE`, `SALES` y `ACCOUNTING` están registrados con status `UP`.
   - Los puertos aleatorios asignados se muestran en los logs de consola o en el dashboard de Eureka.

## Instalación de las Bases de Datos y Tablas

### Almacén (Warehouse - MySQL)

1. **Iniciar el contenedor MySQL**:

   ```bash
   docker run --name mysql-warehouse -e MYSQL_ROOT_PASSWORD=123456 -p 13306:3306 -d mysql:9
   ```

2. **Conectarse a MySQL**:

   ```bash
   docker exec -it mysql-warehouse mysql -u root -p123456
   ```

3. **Crear la base de datos y la tabla**:

   ```sql
   -- Crear la base de datos
   CREATE DATABASE warehouse;
   USE warehouse;
   
   -- Crear tabla product con información de inventario
   CREATE TABLE product (
       id INT PRIMARY KEY AUTO_INCREMENT,
       name VARCHAR(255) NOT NULL,
       description TEXT,
       category VARCHAR(100),
       price DECIMAL(10,2) NOT NULL,
       cost DECIMAL(10,2),
       sku VARCHAR(50) UNIQUE,
       stock_quantity INT NOT NULL DEFAULT 0,
       min_stock_level INT DEFAULT 0,
       max_stock_level INT DEFAULT 1000,
       supplier VARCHAR(255),
       brand VARCHAR(100),
       weight DECIMAL(8,2),
       dimensions VARCHAR(50),
       status ENUM('active', 'inactive', 'discontinued') DEFAULT 'active',
       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
   );
   
   -- Insertar filas de ejemplo
   INSERT INTO product (
       name, 
       description, 
       category, 
       price, 
       cost, 
       sku, 
       stock_quantity, 
       min_stock_level, 
       max_stock_level, 
       supplier, 
       brand, 
       weight, 
       dimensions, 
       status
   ) VALUES 
   (
       'Laptop Dell Inspiron 15', 
       'Laptop con procesador Intel i5, 8GB RAM, 256GB SSD', 
       'Electrónicos', 
       899.99, 
       650.00, 
       'DELL-INS15-001', 
       25, 
       5, 
       100, 
       'Dell Technologies', 
       'Dell', 
       2.10, 
       '35.8 x 24.2 x 2.0 cm', 
       'active'
   ),
   (
       'Smartphone Samsung Galaxy A54', 
       'Smartphone con pantalla 6.4", 128GB almacenamiento, cámara 50MP', 
       'Electrónicos', 
       449.99, 
       320.00, 
       'SAM-GAL-A54-128', 
       45, 
       10, 
       200, 
       'Samsung Electronics', 
       'Samsung', 
       0.20, 
       '15.8 x 7.7 x 0.8 cm', 
       'active'
   ),
   (
       'Cafetera Nespresso Vertuo', 
       'Cafetera de cápsulas con tecnología Centrifusion', 
       'Electrodomésticos', 
       199.99, 
       120.00, 
       'NES-VERT-BLK', 
       12, 
       3, 
       50, 
       'Nespresso', 
       'Nespresso', 
       4.20, 
       '31.7 x 25.4 x 30.5 cm', 
       'active'
   ),
   (
       'Mesa de Oficina Ergonómica', 
       'Mesa ajustable en altura con superficie de roble', 
       'Muebles', 
       299.99, 
       180.00, 
       'DESK-ERG-OAK-120', 
       8, 
       2, 
       30, 
       'Oficina Plus', 
       'ErgoDesk', 
       25.50, 
       '120 x 80 x 75 cm', 
       'active'
   ),
   (
       'Auriculares Sony WH-1000XM5', 
       'Auriculares inalámbricos con cancelación de ruido', 
       'Electrónicos', 
       349.99, 
       250.00, 
       'SONY-WH1000XM5', 
       18, 
       5, 
       80, 
       'Sony Corporation', 
       'Sony', 
       0.25, 
       '19.4 x 17.2 x 8.2 cm', 
       'active'
   ),
   (
       'Zapatillas Running Nike Air Zoom', 
       'Zapatillas deportivas para running con amortiguación Air Zoom', 
       'Deportes', 
       129.99, 
       75.00, 
       'NIKE-AIR-ZOOM-42', 
       35, 
       8, 
       150, 
       'Nike Inc.', 
       'Nike', 
       0.32, 
       'Talla 42', 
       'active'
   ),
   (
       'Libro "Cien Años de Soledad"', 
       'Novela clásica de Gabriel García Márquez', 
       'Libros', 
       15.99, 
       8.00, 
       'BOOK-CIEN-ANOS', 
       120, 
       20, 
       500, 
       'Editorial Sudamericana', 
       'Sudamericana', 
       0.40, 
       '19 x 12 x 3 cm', 
       'active'
   ),
   (
       'Silla Gaming RGB', 
       'Silla ergonómica para gaming con iluminación LED RGB', 
       'Muebles', 
       399.99, 
       220.00, 
       'CHAIR-GAME-RGB', 
       6, 
       2, 
       25, 
       'GameChair Pro', 
       'ProGamer', 
       18.00, 
       '68 x 68 x 132 cm', 
       'active'
   ),
   (
       'Tablet iPad Air 10.9"', 
       'Tablet con chip M1, 64GB, WiFi, pantalla Liquid Retina', 
       'Electrónicos', 
       599.99, 
       450.00, 
       'APPLE-IPAD-AIR-64', 
       15, 
       3, 
       75, 
       'Apple Inc.', 
       'Apple', 
       0.46, 
       '24.8 x 17.9 x 0.6 cm', 
       'active'
   ),
   (
       'Set de Herramientas 120 piezas', 
       'Kit completo de herramientas para hogar con maletín', 
       'Herramientas', 
       89.99, 
       45.00, 
       'TOOLS-SET-120', 
       22, 
       5, 
       100, 
       'Tools & More', 
       'MasterTool', 
       5.20, 
       '45 x 35 x 8 cm', 
       'active'
   );
   
   -- Verificar datos insertados
   SELECT 
       id,
       name,
       category,
       price,
       stock_quantity,
       min_stock_level,
       status
   FROM product 
   ORDER BY id;
   ```

### Ventas y Contabilidad (PostgreSQL)

1. **Iniciar el contenedor PostgreSQL** (un solo contenedor para ambas bases de datos):

   ```bash
   docker run --name postgres-db -e POSTGRES_PASSWORD=123456 -p 15432:5432 -d postgres
   ```

2. **Conectarse a PostgreSQL**:

   ```bash
   docker exec -it postgres-db bash
   # Dentro del contenedor
   su - postgres
   psql
   ```

3. **Crear la base de datos de Ventas (Sales)**:

   ```sql
   -- Crear la base de datos
   CREATE DATABASE sales;
   \c sales
   
   -- Crear tabla Sale para registrar ventas
   CREATE TABLE Sale (
       id SERIAL PRIMARY KEY,
       sale_number VARCHAR(20) UNIQUE NOT NULL,
       product_id INT NOT NULL,
       quantity INT NOT NULL CHECK (quantity > 0),
       unit_price DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
       total_amount DECIMAL(12,2),
       discount_percentage DECIMAL(5,2) DEFAULT 0.00 CHECK (discount_percentage >= 0 AND discount_percentage <= 100),
       discount_amount DECIMAL(10,2) DEFAULT 0.00,
       final_amount DECIMAL(12,2) GENERATED ALWAYS AS (total_amount - discount_amount) STORED,
       sale_date DATE NOT NULL DEFAULT CURRENT_DATE,
       customer_id INT,
       customer_name VARCHAR(255),
       salesperson VARCHAR(100),
       payment_method VARCHAR(50) DEFAULT 'cash',
       payment_status VARCHAR(20) DEFAULT 'pending' CHECK (payment_status IN ('pending', 'paid', 'partial', 'cancelled')),
       notes TEXT,
       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
   );
   
   -- Crear índices para optimizar consultas
   CREATE INDEX idx_sale_product_id ON Sale(product_id);
   CREATE INDEX idx_sale_date ON Sale(sale_date);
   CREATE INDEX idx_sale_customer_id ON Sale(customer_id);
   CREATE INDEX idx_sale_payment_status ON Sale(payment_status);
   CREATE INDEX idx_sale_number ON Sale(sale_number);
   
   -- Crear trigger para actualizar updated_at automáticamente
   CREATE OR REPLACE FUNCTION update_sale_updated_at()
   RETURNS TRIGGER AS $$
   BEGIN
       NEW.updated_at = CURRENT_TIMESTAMP;
       RETURN NEW;
   END;
   $$ language 'plpgsql';
   
   CREATE TRIGGER update_sale_updated_at 
       BEFORE UPDATE ON Sale 
       FOR EACH ROW 
       EXECUTE FUNCTION update_sale_updated_at();
   
   -- Comentarios en la tabla y columnas principales
   COMMENT ON TABLE Sale IS 'Tabla de ventas que registra cada transacción de venta';
   COMMENT ON COLUMN Sale.sale_number IS 'Número único de la venta';
   COMMENT ON COLUMN Sale.product_id IS 'ID del producto vendido (FK a tabla product)';
   COMMENT ON COLUMN Sale.quantity IS 'Cantidad vendida del producto';
   COMMENT ON COLUMN Sale.unit_price IS 'Precio unitario al momento de la venta';
   COMMENT ON COLUMN Sale.total_amount IS 'Monto total calculado automáticamente (cantidad × precio)';
   COMMENT ON COLUMN Sale.final_amount IS 'Monto final después de descuentos';
   ```

4. **Crear la base de datos de Contabilidad (Accounting)**:

   ```sql
   -- Crear la base de datos
   CREATE DATABASE accounting;
   \c accounting
   
   -- Crear tabla journal para registro de diario contable
   CREATE TABLE journal (
       id SERIAL PRIMARY KEY,
       journal_entry_number VARCHAR(20) UNIQUE NOT NULL,
       transaction_date DATE NOT NULL,
       posting_date DATE DEFAULT CURRENT_DATE,
       account_code VARCHAR(20) NOT NULL,
       account_name VARCHAR(255) NOT NULL,
       description TEXT NOT NULL,
       reference_number VARCHAR(50),
       debit_amount DECIMAL(15,2) DEFAULT 0.00,
       credit_amount DECIMAL(15,2) DEFAULT 0.00,
       balance_type CHAR(1) CHECK (balance_type IN ('D', 'C')),
       department VARCHAR(100),
       cost_center VARCHAR(50),
       project_code VARCHAR(50),
       currency_code CHAR(3) DEFAULT 'USD',
       exchange_rate DECIMAL(10,6) DEFAULT 1.000000,
       source_document VARCHAR(100),
       created_by VARCHAR(100) NOT NULL,
       approved_by VARCHAR(100),
       approval_date TIMESTAMP,
       status VARCHAR(20) DEFAULT 'draft' CHECK (status IN ('draft', 'posted', 'reversed')),
       reversed_by_entry VARCHAR(20),
       notes TEXT,
       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
   );
   
   -- Crear índices para mejorar el rendimiento
   CREATE INDEX idx_journal_transaction_date ON journal(transaction_date);
   CREATE INDEX idx_journal_account_code ON journal(account_code);
   CREATE INDEX idx_journal_entry_number ON journal(journal_entry_number);
   CREATE INDEX idx_journal_status ON journal(status);
   CREATE INDEX idx_journal_posting_date ON journal(posting_date);
   
   -- Crear trigger para actualizar updated_at automáticamente
   CREATE OR REPLACE FUNCTION update_updated_at_column()
   RETURNS TRIGGER AS $$
   BEGIN
       NEW.updated_at = CURRENT_TIMESTAMP;
       RETURN NEW;
   END;
   $$ language 'plpgsql';
   
   CREATE TRIGGER update_journal_updated_at 
       BEFORE UPDATE ON journal 
       FOR EACH ROW 
       EXECUTE FUNCTION update_updated_at_column();
   
   -- Constraint para asegurar que cada entrada tenga débito o crédito
   ALTER TABLE journal ADD CONSTRAINT chk_debit_or_credit 
       CHECK (debit_amount > 0 OR credit_amount > 0);
   
   -- Constraint para evitar débito y crédito al mismo tiempo
   ALTER TABLE journal ADD CONSTRAINT chk_not_both_debit_credit 
       CHECK (NOT (debit_amount > 0 AND credit_amount > 0));
   
   -- Comentarios en la tabla y columnas principales
   COMMENT ON TABLE journal IS 'Tabla principal del diario contable para registrar todas las transacciones';
   COMMENT ON COLUMN journal.journal_entry_number IS 'Número único de la entrada del diario';
   COMMENT ON COLUMN journal.transaction_date IS 'Fecha de la transacción';
   COMMENT ON COLUMN journal.posting_date IS 'Fecha de contabilización';
   COMMENT ON COLUMN journal.account_code IS 'Código de la cuenta contable';
   COMMENT ON COLUMN journal.debit_amount IS 'Monto del débito';
   COMMENT ON COLUMN journal.credit_amount IS 'Monto del crédito';
   COMMENT ON COLUMN journal.balance_type IS 'Tipo de saldo: D=Débito, C=Crédito';
   
   -- Trigger para probar fallos con monto 0.99
   CREATE OR REPLACE FUNCTION validate_journal_amounts()
   RETURNS TRIGGER AS $$
   BEGIN
       IF NEW.debit_amount = 0.99 THEN
           RAISE EXCEPTION 'TRANSACTION_TEST_ERROR: debit_amount no puede ser 0.99 - Prueba de transaccionalidad'
               USING ERRCODE = 'P0001', 
                     DETAIL = 'Valor de prueba 0.99 detectado en debit_amount',
                     HINT = 'Use cualquier valor diferente a 0.99 para debit_amount';
       END IF;
       IF NEW.credit_amount = 0.99 THEN
           RAISE EXCEPTION 'TRANSACTION_TEST_ERROR: credit_amount no puede ser 0.99 - Prueba de transaccionalidad'
               USING ERRCODE = 'P0001',
                     DETAIL = 'Valor de prueba 0.99 detectado en credit_amount',
                     HINT = 'Use cualquier valor diferente a 0.99 para credit_amount';
       END IF;
       RETURN NEW;
   END;
   $$ LANGUAGE plpgsql;
   
   CREATE TRIGGER trg_validate_journal_amounts_insert
       BEFORE INSERT ON journal
       FOR EACH ROW
       EXECUTE FUNCTION validate_journal_amounts();
   
   CREATE TRIGGER trg_validate_journal_amounts_update
       BEFORE UPDATE ON journal
       FOR EACH ROW
       EXECUTE FUNCTION validate_journal_amounts();
   ```

5. **Probar las bases de datos con ejemplos**:

   ```sql
   -- Ejemplo en accounting que falla (monto 0.99)
   INSERT INTO journal (
       journal_entry_number,
       transaction_date,
       posting_date,
       account_code,
       account_name,
       description,
       reference_number,
       debit_amount,
       credit_amount,
       balance_type,
       department,
       created_by,
       status,
       notes
   ) VALUES (
       'JE-20250909-003',
       '2025-09-09',
       '2025-09-09',
       '1200',
       'Cuentas por Cobrar',
       'Venta de prueba',
       'SALE-TEST-001',
       0.99,
       0.00,
       'D',
       'VENTAS',
       'SISTEMA_VENTAS',
       'posted',
       'Registro de prueba'
   );
   
   -- Ejemplo en accounting que funciona
   INSERT INTO journal (
       journal_entry_number,
       transaction_date,
       posting_date,
       account_code,
       account_name,
       description,
       reference_number,
       debit_amount,
       credit_amount,
       balance_type,
       department,
       created_by,
       status,
       notes
   ) VALUES (
       'JE-20250909-001',
       '2025-09-09',
       '2025-09-09',
       '1200',
       'Cuentas por Cobrar',
       'Venta de producto',
       'SALE-TEST-002',
       100.00,
       0.00,
       'D',
       'VENTAS',
       'SISTEMA_VENTAS',
       'draft',
       'Registro automático por venta'
   );
   ```

## Pruebas del Sistema

Una vez que los microservicios estén ejecutándose y las bases de datos configuradas, prueba el sistema usando Postman o curl. Las solicitudes se envían a través del gateway (`http://localhost:8080`).

### Caso Exitoso (Venta Normal)

1. **Solicitud en Postman**:

   ```
   POST http://localhost:8080/api/sales
   Content-Type: application/json
   Accept: application/json
   
   {
       "productId": 1,
       "name": "Laptop Dell Inspiron 15",
       "price": 100.00,
       "stockQuantity": 25,
       "quantity": 1
   }
   ```

2. **Respuesta Esperada**:

   - **Status**: HTTP 201 Created.

   - **Cuerpo** (ejemplo):

     ```json
     {
         "id": 1,
         "saleNumber": "SALE-XXXXXX",
         "productId": 1,
         "quantity": 1,
         "unitPrice": 100.00,
         "totalAmount": 100.00,
         "discountPercentage": 0,
         "discountAmount": 0,
         "finalAmount": 100.00,
         "saleDate": "2025-09-09",
         "customerId": null,
         "customerName": null,
         "salesperson": null,
         "paymentMethod": "cash",
         "paymentStatus": "pending",
         "notes": null,
         "createdAt": "2025-09-09TXX:XX:XX",
         "updatedAt": "2025-09-09TXX:XX:XX"
     }
     ```

3. **Verificación**:

   - **Warehouse (MySQL)**:

     ```bash
     docker exec -it mysql-warehouse mysql -u root -p123456
     ```

     ```sql
     USE warehouse;
     SELECT stock_quantity FROM product WHERE id=1;
     ```

     - Esperado: `stock_quantity` disminuye en 1 (ejemplo: de 25 a 24).

   - **Sales (PostgreSQL)**:

     ```bash
     docker exec -it postgres-db psql -U postgres
     ```

     ```sql
     \c sales
     SELECT * FROM Sale WHERE sale_number LIKE 'SALE%';
     ```

     - Esperado: Nueva fila con el `sale_number` de la respuesta.

   - **Accounting (PostgreSQL)**:

     ```sql
     \c accounting
     SELECT * FROM journal WHERE reference_number = 'SALE-XXXXXX';
     ```

     - Esperado: Dos entradas (débito en cuenta `1200` y crédito en `4100`) con `status='draft'`.

### Caso de Fallo (Transacciones Compensatorias)

1. **Solicitud en Postman** (para trigger 0.99):

   ```
   POST http://localhost:8080/api/sales
   Content-Type: application/json
   Accept: application/json
   
   {
       "productId": 1,
       "name": "Laptop Dell Inspiron 15",
       "price": 0.99,
       "stockQuantity": 24,
       "quantity": 1
   }
   ```

2. **Respuesta Esperada**:

   - **Status**: HTTP 500 Internal Server Error.

   - **Cuerpo** (ejemplo):

     ```json
     {
         "status": 500,
         "message": "Sale failed due to accounting error: Error: Journal amount cannot be 0.99 (test trigger)",
         "timestamp": "2025-09-09TXX:XX:XX",
         "path": "/api/sales"
     }
     ```

3. **Verificación del Rollback**:

   - **Warehouse (MySQL)**:

     ```sql
     USE warehouse;
     SELECT stock_quantity FROM product WHERE id=1;
     ```

     - Esperado: `stock_quantity` sin cambios (ejemplo: 24).

   - **Sales (PostgreSQL)**:

     ```sql
     \c sales
     SELECT * FROM Sale WHERE sale_number LIKE 'SALE%';
     ```

     - Esperado: Sin nueva fila (la venta se aborta).

   - **Accounting (PostgreSQL)**:

     ```sql
     \c accounting
     SELECT * FROM journal WHERE reference_number LIKE 'SALE%';
     ```

     - Esperado: Sin nuevas entradas o entradas con `status='reversed'`.

4. **Verificar Logs**:

   - Revisa los logs en las consolas de cada microservicio o en los archivos `target/logs/spring.log`:

     - **Sales**:

       ```
       Starting sale process for saleNumber=SALE-XXXXXX, productId=1, quantity=1
       Fetching product from warehouse for productId=1
       Product found: productId=1, stockQuantity=24
       Creating sale record for saleNumber=SALE-XXXXXX
       Sale created: saleNumber=SALE-XXXXXX, totalAmount=0.99
       Updating stock in warehouse for productId=1, quantity=1
       Stock updated successfully for productId=1
       Registering journal entries for saleNumber=SALE-XXXXXX
       Registering debit journal entry for saleNumber=SALE-XXXXXX
       Sale failed for saleNumber=SALE-XXXXXX: Error: Journal amount cannot be 0.99 (test trigger)
       Compensating stock for productId=1, quantity=1
       Compensating debit journal entry: JE-20250909-XXXXX
       ```

     - **Warehouse**:

       ```
       Updating stock for productId=1, quantity=1
       Stock updated for productId=1: new stock=23
       Compensating stock for productId=1, quantity=1
       Stock compensated for productId=1: new stock=24
       ```

     - **Accounting**:

       ```
       Registering journal entry: accountCode=1200, amount=0.99, referenceNumber=SALE-XXXXXX
       Journal amount cannot be 0.99: accountCode=1200, referenceNumber=SALE-XXXXXX
       Compensating journal entry: entryNumber=JE-20250909-XXXXX
       Journal entry compensated: entryNumber=JE-20250909-XXXXX, reversedBy=JE-20250909-YYYYY
       ```

## Solución de Problemas

- **Microservicio no se registra en Eureka**: Verifica que el servicio discovery esté ejecutándose (`http://localhost:8761`) y que los demás servicios tengan `eureka.client.register-with-eureka=true` en sus `application.properties`.
- **Error de conexión a la base de datos**: Asegúrate de que los contenedores Docker estén ejecutándose (`docker ps`) y que los puertos (13306 para MySQL, 15432 para PostgreSQL) estén accesibles.
- **Rollback no funciona**: Revisa los logs para confirmar que se ejecutan `compensateStock` y `compensateJournal`. Verifica el código en `sales/src/main/java/bo/edu/ucb/ms/sales/bl/CompleteSaleBl.java`.
- **Trigger 0.99 no se dispara**: Ejecuta el INSERT de prueba en la tabla `journal` para confirmar que el trigger está activo en la base de datos `accounting`.

**Logs no visibles**: Revisa los logs en `target/logs/spring.log` o en la consola donde ejecutaste `mvn spring-boot:run`.