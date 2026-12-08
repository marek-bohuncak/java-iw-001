package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.Site;
import com.example.fleet.exception.AssetNotFoundException;
import com.example.fleet.exception.AssetTransferException;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AssetService {

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private SiteCache siteCache;

    public Asset getAsset(Long id) {
        return findAssetCached(id);
    }

    @Cacheable("assets")
    public Asset findAssetCached(Long id) {
        return assetRepository.findById(id).orElse(null);
    }

    public List<Asset> getAllAssets() {
        return assetRepository.findAll();
    }

    public List<Asset> search(String query, String sortBy, String direction) {
        return assetRepository.search(query, sortBy, direction);
    }

    public Asset createAsset(Asset asset) {
        if (asset.getStatus() == null) {
            asset.setStatus(AssetStatus.ACTIVE);
        }
        return assetRepository.insert(asset);
    }

    /**
     * Imports a batch of assets coming from the dealer system. The same machine is often
     * delivered more than once in a file, so duplicates (same serial number) are dropped.
     */
    public List<Asset> bulkImport(List<Asset> assets) {
        Set<Asset> unique = new HashSet<>(assets);
        List<Asset> created = new ArrayList<>();
        for (Asset asset : unique) {
            created.add(createAsset(asset));
        }
        return created;
    }

    public Asset updateAsset(Long id, Asset asset) {
        asset.setId(id);
        assetRepository.update(asset);
        return asset;
    }

    public void deleteAsset(Long id) {
        assetRepository.delete(id);
    }

    /**
     * Moves an asset to another site and records the transfer in the audit table.
     */
    @Transactional
    public Asset transferAsset(Long assetId, Long toSiteId, String reason) throws AssetTransferException {
        Asset asset = getAsset(assetId);
        if (asset == null) {
            throw new AssetNotFoundException(assetId);
        }
        Long fromSiteId = asset.getSiteId();

        assetRepository.updateSite(assetId, toSiteId);

        Site target = siteCache.get(toSiteId);
        int assetsOnSite = assetRepository.countBySite(toSiteId);
        if (assetsOnSite > target.getMaxAssets()) {
            throw new AssetTransferException("Site " + target.getName() + " is at capacity (" + target.getMaxAssets() + ")");
        }

        transferRepository.insert(assetId, fromSiteId, toSiteId, reason);
        asset.setSiteId(toSiteId);
        return asset;
    }
}
