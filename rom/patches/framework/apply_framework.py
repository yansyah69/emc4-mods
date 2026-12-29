#!/usr/bin/env python3
"""Patch HyperOS 4 framework.jar: Emc-4 bootstrap + CorePatch + NishTools integrity hooks.

NishTools rootless integrity hooks (PropImitationHooks, KeyboxImitationHooks)
adapted from https://github.com/nischay12089/NishTools by nischay12089.
Note: Strong Integrity still requires a valid, unrevoked keybox.xml in
/data/system/pif/keybox.xml; software KeyboxGenerator is imitation-only.
"""
from __future__ import annotations

import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "common"))
from nish_dex import bump_locals, find_first_instruction_pos  # noqa: E402
from smali_patch import backup, find_file, patch_method, read, write  # noqa: E402


BOOTSTRAP_CALL_APP = (
    "    invoke-static {p1}, Lemc4/Emc4Bootstrap;->install(Landroid/app/Application;)V\n"
)


def copy_bootstrap(decoded: Path) -> None:
    src = Path(__file__).with_name("Emc4Bootstrap.smali")
    dst_dir = decoded / "smali" / "emc4"
    dst_dir.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dst_dir / "Emc4Bootstrap.smali")


def patch_instrumentation(decoded: Path) -> None:
    path = find_file(decoded, "android/app/Instrumentation.smali")
    if not path:
        raise SystemExit("Instrumentation.smali not found")
    backup(path)
    text = read(path)
    text, ok = patch_method(text, "callApplicationOnCreate(Landroid/app/Application;)V", BOOTSTRAP_CALL_APP)
    if not ok:
        raise SystemExit("callApplicationOnCreate not found")

    # NishTools PropImitationHooks.setProps(Context) in both newApplication overloads
    if "Lcom/android/internal/pif/PropImitationHooks;->setProps" not in text:
        pat1 = re.compile(
            r"(\.method public static (?:whitelist )?newApplication\(Ljava/lang/Class;Landroid/content/Context;\)Landroid/app/Application;.*?\.locals \d+[^\n]*\n(?:[ \t]*\.(?:param|annotation|end annotation|line|local|prologue)[^\n]*\n)*)",
            re.DOTALL,
        )
        m1 = pat1.search(text)
        if not m1:
            raise SystemExit("Could not locate static Instrumentation.newApplication(Class, Context)")
        m1_start = m1.start()
        m1_end = text.find(".end method", m1_start)
        block1 = text[m1_start:m1_end]
        target1 = "    invoke-virtual {p0}, Ljava/lang/Class;->newInstance()Ljava/lang/Object;"
        if target1 not in block1:
            raise SystemExit("Unexpected body in static Instrumentation.newApplication")
        hook1 = "    invoke-static {p1}, Lcom/android/internal/pif/PropImitationHooks;->setProps(Landroid/content/Context;)V\n\n"
        block1 = block1.replace(target1, hook1 + target1, 1)
        text = text[:m1_start] + block1 + text[m1_end:]

        m2 = re.search(
            r"\.method public (?:whitelist )?newApplication\(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Context;\)Landroid/app/Application;",
            text,
        )
        if not m2:
            raise SystemExit("Could not locate Instrumentation.newApplication(ClassLoader, String, Context)")
        idx2 = m2.start()
        m2_end = text.find(".end method", idx2)
        block2 = text[idx2:m2_end]
        target2 = "    invoke-virtual {p3}, Landroid/content/Context;->getPackageName()Ljava/lang/String;"
        if target2 not in block2:
            raise SystemExit("Unexpected body in Instrumentation.newApplication(ClassLoader, ...)")
        hook2 = "    invoke-static {p3}, Lcom/android/internal/pif/PropImitationHooks;->setProps(Landroid/content/Context;)V\n\n"
        block2 = block2.replace(target2, hook2 + target2, 1)
        text = text[:idx2] + block2 + text[m2_end:]
        print("patched Instrumentation.newApplication -> PropImitationHooks.setProps")

    write(path, text)
    print("patched Instrumentation.callApplicationOnCreate")


def patch_system_properties(decoded: Path) -> None:
    path = find_file(decoded, "android/os/SystemProperties.smali")
    if not path:
        print("WARN: SystemProperties.smali missing")
        return
    backup(path)
    text = read(path)
    if "Lemc4/Emc4Bootstrap;->spoofProp" not in text:
        text = text.replace(
            "invoke-static {p0}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n",
            "invoke-static {p0}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n"
            "    invoke-static {p0, v0}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n",
        )
        text = text.replace(
            "invoke-static {p0, p1}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n",
            "invoke-static {p0, p1}, Landroid/os/SystemProperties;->native_get(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n"
            "    invoke-static {p0, v0}, Lemc4/Emc4Bootstrap;->spoofProp(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;\n"
            "    move-result-object v0\n",
        )
    write(path, text)
    print("patched SystemProperties.get")


def patch_package_manager(decoded: Path) -> None:
    path = find_file(decoded, "android/app/ApplicationPackageManager.smali")
    if not path:
        print("WARN: ApplicationPackageManager.smali missing")
        return
    backup(path)
    text = read(path)

    if "Lcom/android/internal/pif/PropImitationHooks;->overrideSystemFeature" not in text:
        m = re.search(
            r"\.method public (?:whitelist |test-api |blacklist )*hasSystemFeature\(Ljava/lang/String;I\)Z",
            text,
        )
        if not m:
            raise SystemExit("Could not locate ApplicationPackageManager.hasSystemFeature(String, int)")
        idx = m.start()
        end = text.find(".end method", idx)
        block = bump_locals(text[idx:end], 2)
        insert_pos = find_first_instruction_pos(block)
        hook = (
            "    invoke-static {p1}, Lcom/android/internal/pif/PropImitationHooks;->overrideSystemFeature"
            "(Ljava/lang/String;)Ljava/lang/Boolean;\n\n"
            "    move-result-object v0\n\n"
            "    if-eqz v0, :cond_pif_feat\n\n"
            "    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z\n\n"
            "    move-result v1\n\n"
            "    return v1\n\n"
            "    :cond_pif_feat\n"
        )
        block = block[:insert_pos] + hook + block[insert_pos:]
        text = text[:idx] + block + text[end:]
        write(path, text)
        print("patched ApplicationPackageManager.hasSystemFeature -> PropImitationHooks.overrideSystemFeature")
    else:
        print("[skip] ApplicationPackageManager.hasSystemFeature already patched")


def patch_apk_verifier(decoded: Path) -> None:
    path = find_file(decoded, "android/util/apk/ApkSignatureVerifier.smali")
    if not path:
        print("WARN: ApkSignatureVerifier.smali missing")
        return
    backup(path)
    text = read(path)
    changed = False
    for sig in (
        "verifyV3Signature(Ljava/lang/String;Landroid/util/apk/ApkSignatureVerifier$SigningDetails;)Landroid/util/apk/ApkSignatureVerifier$SigningDetails;",
    ):
        if sig.split("(")[0] in text:
            changed = True
    old = 'const-string v0, "APK Signature Scheme v3 signer #1: APK integrity check failed"'
    if old in text:
        text = text.replace(
            old,
            'const-string v0, "EMC4 CorePatch: ignored v3 digest mismatch"',
        )
        changed = True
    write(path, text)
    print("patched ApkSignatureVerifier" if changed else "ApkSignatureVerifier scanned")


def patch_keystore2(decoded: Path) -> None:
    path = find_file(decoded, "android/security/KeyStore2.smali")
    if not path:
        raise SystemExit("KeyStore2.smali not found")
    backup(path)
    text = read(path)
    if "Lcom/android/internal/pif/KeyboxImitationHooks;->onDeleteKey" in text:
        print("[skip] KeyStore2 already patched")
        return

    # 1. getKeyEntry
    m = re.search(
        r"\.method public (?:blacklist )?getKeyEntry\(Landroid/system/keystore2/KeyDescriptor;\)Landroid/system/keystore2/KeyEntryResponse;",
        text,
    )
    if not m:
        raise SystemExit("Could not locate KeyStore2.getKeyEntry")
    idx = m.start()
    end = text.find(".end method", idx)
    block = bump_locals(text[idx:end], 2)
    call_m = re.search(
        r"    (invoke-(?:virtual|direct)) \{p0, (v\d+)\}, Landroid/security/KeyStore2;->handleRemoteExceptionWithRetry"
        r"\(Landroid/security/KeyStore2\$CheckedRemoteRequest;\)Ljava/lang/Object;\s+"
        r"move-result-object (v\d+)\s+"
        r"check-cast \3, Landroid/system/keystore2/KeyEntryResponse;\s+"
        r"(?:\.line \d+\s+)?"
        r"return-object \3",
        block,
    )
    if not call_m:
        raise SystemExit("Unexpected body in KeyStore2.getKeyEntry")
    invoke_op, req_reg = call_m.group(1), call_m.group(2)
    replacement = (
        f"    :try_start_pif_get\n"
        f"    {invoke_op} {{p0, {req_reg}}}, Landroid/security/KeyStore2;->handleRemoteExceptionWithRetry"
        f"(Landroid/security/KeyStore2$CheckedRemoteRequest;)Ljava/lang/Object;\n\n"
        f"    move-result-object v0\n\n"
        f"    check-cast v0, Landroid/system/keystore2/KeyEntryResponse;\n"
        f"    :try_end_pif_get\n"
        f"    .catch Ljava/lang/Throwable; {{:try_start_pif_get .. :try_end_pif_get}} :catch_pif_get\n\n"
        f"    const/4 v1, 0x0\n\n"
        f"    goto :goto_pif_after_get\n\n"
        f"    :catch_pif_get\n"
        f"    move-exception v1\n\n"
        f"    const/4 v0, 0x0\n\n"
        f"    :goto_pif_after_get\n"
        f"    invoke-static {{p1, v0, v1}}, Lcom/android/internal/pif/KeyboxImitationHooks;->onGetKeyEntry"
        f"(Landroid/system/keystore2/KeyDescriptor;Landroid/system/keystore2/KeyEntryResponse;Ljava/lang/Throwable;)"
        f"Landroid/system/keystore2/KeyEntryResponse;\n\n"
        f"    move-result-object v0\n\n"
        f"    return-object v0"
    )
    block = block[: call_m.start()] + replacement + block[call_m.end() :]
    text = text[:idx] + block + text[end:]

    # 2. deleteKey & delete
    for meth_pat, label_sfx in [
        (r"\.method public (?:blacklist )?deleteKey\(Landroid/system/keystore2/KeyDescriptor;\)V", "delkey"),
        (r"\.method (?:blacklist )?delete\(Landroid/system/keystore2/KeyDescriptor;\)V", "del"),
    ]:
        dm = re.search(meth_pat, text)
        if not dm:
            continue
        d_idx = dm.start()
        d_end = text.find(".end method", d_idx)
        d_block = bump_locals(text[d_idx:d_end], 2)
        d_call = re.search(
            r"    (invoke-(?:virtual|direct)) \{p0, (v\d+)\}, Landroid/security/KeyStore2;->handleRemoteExceptionWithRetry"
            r"\(Landroid/security/KeyStore2\$CheckedRemoteRequest;\)Ljava/lang/Object;\s+"
            r"(?:\.line \d+\s+)?"
            r"return-void",
            d_block,
        )
        if not d_call:
            raise SystemExit(f"Unexpected body in KeyStore2.{label_sfx}")
        invoke_op, req_reg = d_call.group(1), d_call.group(2)
        d_rep = (
            f"    invoke-static {{p1}}, Lcom/android/internal/pif/KeyboxImitationHooks;->onDeleteKey"
            f"(Landroid/system/keystore2/KeyDescriptor;)Z\n\n"
            f"    move-result v1\n\n"
            f"    :try_start_pif_{label_sfx}\n"
            f"    {invoke_op} {{p0, {req_reg}}}, Landroid/security/KeyStore2;->handleRemoteExceptionWithRetry"
            f"(Landroid/security/KeyStore2$CheckedRemoteRequest;)Ljava/lang/Object;\n"
            f"    :try_end_pif_{label_sfx}\n"
            f"    .catch Landroid/security/KeyStoreException; {{:try_start_pif_{label_sfx} .. :try_end_pif_{label_sfx}}} :catch_pif_{label_sfx}\n\n"
            f"    return-void\n\n"
            f"    :catch_pif_{label_sfx}\n"
            f"    move-exception v0\n\n"
            f"    invoke-static {{v1, v0}}, Lcom/android/internal/pif/KeyboxImitationHooks;->shouldSwallowDeleteError"
            f"(ZLandroid/security/KeyStoreException;)Z\n\n"
            f"    move-result v1\n\n"
            f"    if-nez v1, :cond_pif_{label_sfx}_ok\n\n"
            f"    throw v0\n\n"
            f"    :cond_pif_{label_sfx}_ok\n"
            f"    return-void"
        )
        d_block = d_block[: d_call.start()] + d_rep + d_block[d_call.end() :]
        text = text[:d_idx] + d_block + text[d_end:]

    # 3. lambda$getSecurityLevel
    gm = re.search(
        r"\.method static synthetic (?:blacklist )?lambda\$getSecurityLevel\$\d+\(ILandroid/system/keystore2/IKeystoreService;\)Landroid/security/KeyStoreSecurityLevel;",
        text,
    )
    if gm:
        g_idx = gm.start()
        g_end = text.find(".end method", g_idx)
        g_block = text[g_idx:g_end]
        g_call = re.search(
            r"(invoke-interface \{p1, p0\}, Landroid/system/keystore2/IKeystoreService;->getSecurityLevel"
            r"\(I\)Landroid/system/keystore2/IKeystoreSecurityLevel;\s+move-result-object (v\d+))",
            g_block,
        )
        if g_call:
            b_reg = g_call.group(2)
            g_hook = (
                f"\n\n    invoke-static {{p0, {b_reg}}}, Lcom/android/internal/pif/KeyboxImitationHooks;->onGetSecurityLevel"
                f"(ILandroid/system/keystore2/IKeystoreSecurityLevel;)V"
            )
            g_block = g_block[: g_call.end()] + g_hook + g_block[g_call.end() :]
            text = text[:g_idx] + g_block + text[g_end:]
            print("patched KeyStore2.lambda$getSecurityLevel")

    write(path, text)
    print("patched KeyStore2 -> KeyboxImitationHooks")


def patch_keystore_security_level(decoded: Path) -> None:
    path = find_file(decoded, "android/security/KeyStoreSecurityLevel.smali")
    if not path:
        raise SystemExit("KeyStoreSecurityLevel.smali not found")
    backup(path)
    text = read(path)
    if "Lcom/android/internal/pif/KeyboxImitationHooks;->afterGenerateKey" in text:
        print("[skip] KeyStoreSecurityLevel already patched")
        return

    # 1. generateKey
    m_sig = re.search(
        r"\.method public (?:blacklist )?generateKey\(Landroid/system/keystore2/KeyDescriptor;Landroid/system/keystore2/KeyDescriptor;Ljava/util/Collection;I\[B\)Landroid/system/keystore2/KeyMetadata;",
        text,
    )
    if not m_sig:
        raise SystemExit("Could not locate KeyStoreSecurityLevel.generateKey")
    idx = m_sig.start()
    end = text.find(".end method", idx)
    block = bump_locals(text[idx:end], 7)
    m = re.search(
        r"    invoke-direct \{p0, (v\d+)\}, Landroid/security/KeyStoreSecurityLevel;->(retryBusyException|handleExceptions)"
        r"\(Landroid/security/CheckedRemoteRequest;\)Ljava/lang/Object;\s+"
        r"move-result-object (v\d+|p\d+)\s+"
        r"check-cast \3, Landroid/system/keystore2/KeyMetadata;\s+"
        r"(?:\.line \d+\s+)?"
        r"return-object \3",
        block,
    )
    if not m:
        raise SystemExit("Unexpected body in KeyStoreSecurityLevel.generateKey")
    lambda_reg, helper_name = m.group(1), m.group(2)
    replacement = (
        f"    iget-object v1, p0, Landroid/security/KeyStoreSecurityLevel;->mSecurityLevel:Landroid/system/keystore2/IKeystoreSecurityLevel;\n\n"
        f"    invoke-static {{v1, p1, p3}}, Lcom/android/internal/pif/KeyboxImitationHooks;->beforeGenerateKey"
        f"(Landroid/system/keystore2/IKeystoreSecurityLevel;Landroid/system/keystore2/KeyDescriptor;Ljava/util/Collection;)"
        f"Landroid/system/keystore2/KeyMetadata;\n\n"
        f"    move-result-object v3\n\n"
        f"    if-eqz v3, :cond_pif_hw_gen\n\n"
        f"    return-object v3\n\n"
        f"    :cond_pif_hw_gen\n"
        f"    :try_start_pif_gen\n"
        f"    invoke-direct {{p0, {lambda_reg}}}, Landroid/security/KeyStoreSecurityLevel;->{helper_name}"
        f"(Landroid/security/CheckedRemoteRequest;)Ljava/lang/Object;\n\n"
        f"    move-result-object v3\n\n"
        f"    check-cast v3, Landroid/system/keystore2/KeyMetadata;\n"
        f"    :try_end_pif_gen\n"
        f"    .catch Ljava/lang/Throwable; {{:try_start_pif_gen .. :try_end_pif_gen}} :catch_pif_gen\n\n"
        f"    const/4 v5, 0x0\n\n"
        f"    goto :goto_pif_after_gen\n\n"
        f"    :catch_pif_gen\n"
        f"    move-exception v5\n\n"
        f"    const/4 v3, 0x0\n\n"
        f"    :goto_pif_after_gen\n"
        f"    invoke-static {{v1, p1, p3, v3, v5}}, Lcom/android/internal/pif/KeyboxImitationHooks;->afterGenerateKey"
        f"(Landroid/system/keystore2/IKeystoreSecurityLevel;Landroid/system/keystore2/KeyDescriptor;Ljava/util/Collection;"
        f"Landroid/system/keystore2/KeyMetadata;Ljava/lang/Throwable;)Landroid/system/keystore2/KeyMetadata;\n\n"
        f"    move-result-object v3\n\n"
        f"    return-object v3"
    )
    block = block[: m.start()] + replacement + block[m.end() :]
    text = text[:idx] + block + text[end:]

    # 2. createOperation
    m_op = re.search(
        r"\.method public (?:blacklist )?createOperation\(Landroid/system/keystore2/KeyDescriptor;Ljava/util/Collection;\)Landroid/security/KeyStoreOperation;",
        text,
    )
    if not m_op:
        raise SystemExit("Could not locate KeyStoreSecurityLevel.createOperation")
    op_idx = m_op.start()
    op_end = text.find(".end method", op_idx)
    op_block = bump_locals(text[op_idx:op_end], 1)
    op_anchor = "    invoke-static {}, Landroid/os/StrictMode;->noteDiskWrite()V"
    if op_anchor not in op_block:
        raise SystemExit("Unexpected body in KeyStoreSecurityLevel.createOperation")
    op_hook = (
        op_anchor + "\n\n"
        "    invoke-static {p1, p2}, Lcom/android/internal/pif/KeyboxImitationHooks;->onCreateOperation"
        "(Landroid/system/keystore2/KeyDescriptor;Ljava/util/Collection;)Landroid/security/KeyStoreOperation;\n\n"
        "    move-result-object v0\n\n"
        "    if-eqz v0, :cond_pif_hw_op\n\n"
        "    return-object v0\n\n"
        "    :cond_pif_hw_op"
    )
    op_block = op_block.replace(op_anchor, op_hook, 1)
    text = text[:op_idx] + op_block + text[op_end:]

    write(path, text)
    print("patched KeyStoreSecurityLevel -> KeyboxImitationHooks")


def patch_keystore_chain(decoded: Path) -> None:
    path = find_file(decoded, "android/security/keystore2/AndroidKeyStoreSpi.smali")
    if not path:
        raise SystemExit("AndroidKeyStoreSpi.smali not found")
    backup(path)
    text = read(path)
    if "Lcom/android/internal/pif/KeyboxImitationHooks;->onEngineGetCertificateChain" in text:
        print("[skip] AndroidKeyStoreSpi already patched")
        return

    m = re.search(
        r"\.method public (?:whitelist |test-api )*engineGetCertificateChain\(Ljava/lang/String;\)\[Ljava/security/cert/Certificate;",
        text,
    )
    if not m:
        raise SystemExit("Could not locate AndroidKeyStoreSpi.engineGetCertificateChain")
    idx = m.start()
    end = text.find(".end method", idx)
    block = text[idx:end]
    target = "    invoke-direct {p0, p1}, Landroid/security/keystore2/AndroidKeyStoreSpi;->getKeyMetadata(Ljava/lang/String;)Landroid/system/keystore2/KeyEntryResponse;"
    if target not in block:
        raise SystemExit("Unexpected body in AndroidKeyStoreSpi.engineGetCertificateChain")
    hook = "    invoke-static {}, Lcom/android/internal/pif/KeyboxImitationHooks;->onEngineGetCertificateChain()V\n\n"
    block = block.replace(target, hook + target, 1)
    text = text[:idx] + block + text[end:]

    write(path, text)
    print("patched AndroidKeyStoreSpi.engineGetCertificateChain -> KeyboxImitationHooks")


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("usage: apply_framework.py <apktool-decoded-framework-dir>")
    decoded = Path(sys.argv[1])
    copy_bootstrap(decoded)
    patch_instrumentation(decoded)
    patch_system_properties(decoded)
    patch_package_manager(decoded)
    patch_apk_verifier(decoded)
    patch_keystore2(decoded)
    patch_keystore_security_level(decoded)
    patch_keystore_chain(decoded)
    print("framework.jar patches applied (Emc-4 + NishTools integrity)")


if __name__ == "__main__":
    main()
