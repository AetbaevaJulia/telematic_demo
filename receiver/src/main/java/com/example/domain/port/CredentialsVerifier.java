package com.example.domain.port;

import com.example.domain.model.DeviceId;

public interface CredentialsVerifier {
    boolean verify(DeviceId deviceId, String password);
}
