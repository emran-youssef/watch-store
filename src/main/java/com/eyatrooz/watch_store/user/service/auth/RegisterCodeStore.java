package com.eyatrooz.watch_store.user.service.auth;

public interface RegisterCodeStore {

    void saveCode(String email, String code);
    boolean useCode(String email, String code);
}
