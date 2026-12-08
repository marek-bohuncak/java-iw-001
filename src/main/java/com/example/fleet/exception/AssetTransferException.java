package com.example.fleet.exception;

/**
 * Business failure while moving an asset between sites. Callers must handle it explicitly.
 */
public class AssetTransferException extends Exception {

    public AssetTransferException(String message) {
        super(message);
    }
}
