package com.sanad.hadith.dataset

import com.sanad.hadith.core.datasetpackage.TrustedKey

/**
 * Public keys whose signatures the app accepts on dataset packages (docs/DATASET_PACKAGE.md).
 *
 * EMPTY ON PURPOSE: no key has been created by the owner yet, and no dataset has completed licensing
 * and provenance verification. With no trusted key, EVERY package is refused at the signature step.
 *
 * To add the owner's key (after `keygen`, see docs/DATASET_PACKAGE.md), add one line such as:
 *     TrustedKey.fromHex("<64 hex characters from the .public-key file>", label = "SANAD owner key 1"),
 * Only PUBLIC keys go here. A private key must never be in the app or in the repository.
 */
object TrustedDatasetKeys {
    val keys: List<TrustedKey> = emptyList()
}

/**
 * Signed dataset packages shipped inside the app (app/src/main/assets/datasets/<name>.sanad).
 * Installed through the same checks as a package chosen by the user, if no dataset is active yet.
 * EMPTY ON PURPOSE (see [TrustedDatasetKeys]).
 */
object BundledPackages {
    val assetNames: List<String> = emptyList()
}
