-- Los identificadores coinciden con el catálogo original de TechStore.
INSERT INTO roles (id, nombre)
SELECT catalogo.id, catalogo.nombre
FROM (
    SELECT 1 AS id, 'Administrador' AS nombre
    UNION ALL SELECT 2, 'Vendedor'
    UNION ALL SELECT 5, 'Almacenero'
) AS catalogo
WHERE NOT EXISTS (
    SELECT 1 FROM roles AS existente WHERE existente.nombre = catalogo.nombre
);
