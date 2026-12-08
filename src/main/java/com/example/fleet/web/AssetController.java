package com.example.fleet.web;

import com.example.fleet.domain.Asset;
import com.example.fleet.exception.AssetTransferException;
import com.example.fleet.service.AssetService;
import com.example.fleet.web.dto.TransferRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/assets")
public class AssetController {

    @Autowired
    private AssetService assetService;

    @GetMapping
    public List<Asset> list() {
        return assetService.getAllAssets();
    }

    @GetMapping("/search")
    public List<Asset> search(@RequestParam String q,
                              @RequestParam(defaultValue = "id") String sortBy,
                              @RequestParam(defaultValue = "asc") String direction) {
        return assetService.search(q, sortBy, direction);
    }

    @GetMapping("/{id}")
    public Asset get(@PathVariable Long id) {
        return assetService.getAsset(id);
    }

    @PostMapping
    public Asset create(@RequestBody Asset asset) {
        return assetService.createAsset(asset);
    }

    @PostMapping("/bulk")
    public List<Asset> bulkImport(@RequestBody List<Asset> assets) {
        return assetService.bulkImport(assets);
    }

    @PutMapping("/{id}")
    public Asset update(@PathVariable Long id, @RequestBody Asset asset) {
        return assetService.updateAsset(id, asset);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        assetService.deleteAsset(id);
    }

    @PostMapping("/{id}/transfer")
    public ResponseEntity<?> transfer(@PathVariable Long id, @RequestBody TransferRequest request) {
        try {
            return ResponseEntity.ok(assetService.transferAsset(id, request.toSiteId(), request.reason()));
        } catch (AssetTransferException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }
}
