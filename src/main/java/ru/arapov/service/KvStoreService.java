package ru.arapov.service;

import com.google.protobuf.ByteString;
import io.grpc.stub.StreamObserver;
import ru.arapov.wrapper.TarantoolClientWrapper;
import ru.arapov.grpc.KVStoreGrpc;
import ru.arapov.grpc.KVStoreProto.*;
import java.util.List;

public class KvStoreService extends KVStoreGrpc.KVStoreImplBase {

    private final TarantoolClientWrapper tarantool;

    public KvStoreService(TarantoolClientWrapper tarantool) {
        this.tarantool = tarantool;
    }

    @Override
    public void put(PutRequest request, StreamObserver<PutResponse> responseObserver) {
        String key = request.getKey();
        byte[] value = request.getValue().toByteArray();
        if (value != null && value.length == 0) {
            value = null;
        }

        tarantool.put(key, value).thenAccept(success -> {
            responseObserver.onNext(PutResponse.newBuilder().setSuccess(success).build());
            responseObserver.onCompleted();
        }).exceptionally(ex -> {
            responseObserver.onError(ex);
            return null;
        });
    }

    @Override
    public void get(GetRequest request, StreamObserver<GetResponse> responseObserver) {
        String key = request.getKey();

        tarantool.get(key).thenAccept(value -> {
            GetResponse.Builder builder = GetResponse.newBuilder();
            if (value != null) {
                builder.setValue(ByteString.copyFrom(value));
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        }).exceptionally(ex -> {
            responseObserver.onError(ex);
            return null;
        });
    }

    @Override
    public void delete(DeleteRequest request, StreamObserver<DeleteResponse> responseObserver) {
        String key = request.getKey();

        tarantool.delete(key).thenAccept(success -> {
            responseObserver.onNext(DeleteResponse.newBuilder().setSuccess(success).build());
            responseObserver.onCompleted();
        }).exceptionally(ex -> {
            responseObserver.onError(ex);
            return null;
        });
    }

    @Override
    public void range(RangeRequest request, StreamObserver<RangeResponse> responseObserver) {
        List<TarantoolClientWrapper.KeyValueEntry> entries = tarantool.range(
                request.getKeySince(), request.getKeyTo());

        for (var entry : entries) {
            responseObserver.onNext(RangeResponse.newBuilder()
                    .setKey(entry.key())
                    .setValue(ByteString.copyFrom(entry.value()))
                    .build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void count(CountRequest request, StreamObserver<CountResponse> responseObserver) {
        tarantool.count().thenAccept(count -> {
            responseObserver.onNext(CountResponse.newBuilder().setCount(count).build());
            responseObserver.onCompleted();
        }).exceptionally(ex -> {
            responseObserver.onError(ex);
            return null;
        });
    }
}
