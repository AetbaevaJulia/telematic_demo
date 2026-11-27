package com.example.infrastructure.security;

import com.example.domain.model.DeviceId;
import com.example.domain.port.CredentialsVerifier;

public class AcceptAllCredentialsVerifier implements CredentialsVerifier {
    @Override
    public boolean verify(DeviceId deviceId, String password) {
        return true;
    }
}
