# Запуск Tarantool

## Локальный запуск через WSL/Ubuntu

### Создать файл `init.lua`:

```lua
box.cfg{
    listen = '0.0.0.0:3301',
    memtx_memory = 1073741824
}

box.schema.space.create('KV', { if_not_exists = true })

box.space.KV:format({
    {name = 'key', type = 'string'},
    {name = 'value', type = 'varbinary', is_nullable = true}
})

box.space.KV:create_index('primary', {
    type = 'TREE',
    parts = {'key'},
    if_not_exists = true
})

box.schema.user.grant('guest', 'read,write,execute', 'universe')
```

### Запуск
```init
tarantool init.lua
```
### После 
#### запустить Main.class. Там внутри уже есть тесты основных методов.

---

## Запуск через KvServer.class

### Сервер запустится на 8080. Потом протестировать запросы через grpcurl. Пример:

```examle
grpcurl -plaintext -d '{"key":"user:1"}' localhost:8080 ru.arapov.grpc.KVStore/Get
```
