export async function promoteCatalog({ checkCatalogUpgrade, stopCatalog, restartCatalog }, baseline, candidate) {
  throw new Error('Run the JAR compatibility check before allowing a catalog restart');
}

export async function reviewCatalogRollover({ original, send, sendRaw, stopCatalog, restartCatalog, checkCatalogUpgrade }) {
  throw new Error('Verify that rejected, approved and rolled-back releases preserve the expected service state');
}
