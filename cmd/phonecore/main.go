//go:build android

// Command phonecore exposes internal/core to the independent Android phone UI through JNI.
package main

/*
#include <jni.h>
#include <stdlib.h>
#include <string.h>

static char* phone_jstring(JNIEnv* env, jstring s) {
    if (s == NULL) return strdup("");
    const char* c = (*env)->GetStringUTFChars(env, s, NULL);
    if (c == NULL) return strdup("");
    char* out = strdup(c);
    (*env)->ReleaseStringUTFChars(env, s, c);
    return out;
}
static jstring phone_newstring(JNIEnv* env, const char* s) { return (*env)->NewStringUTF(env, s); }
*/
import "C"

import (
    "encoding/json"
    "fmt"
    "strings"
    "sync"
    "unsafe"

    "douyin/internal/core"
)

var (
    coreMu sync.Mutex
    running *core.Core
)

func goString(env *C.JNIEnv, s C.jstring) string {
    p := C.phone_jstring(env, s)
    defer C.free(unsafe.Pointer(p))
    return C.GoString(p)
}

func javaString(env *C.JNIEnv, s string) C.jstring {
    // JSON escape non-ASCII because JNI NewStringUTF uses modified UTF-8.
    var b strings.Builder
    for _, r := range s {
        if r < 0x80 { b.WriteRune(r) } else if r < 0x10000 { fmt.Fprintf(&b, `\u%04x`, r) } else {
            r -= 0x10000
            fmt.Fprintf(&b, `\u%04x\u%04x`, 0xd800+(r>>10), 0xdc00+(r&0x3ff))
        }
    }
    p := C.CString(b.String())
    defer C.free(unsafe.Pointer(p))
    return C.phone_newstring(env, p)
}

func resultJSON(info core.Info) string { b, _ := json.Marshal(info); return string(b) }

//export Java_dev_margbug_mydouyin_phone_core_CoreBridge_startCore
func Java_dev_margbug_mydouyin_phone_core_CoreBridge_startCore(env *C.JNIEnv, this C.jobject, dataDir, cacheDir, configJSON C.jstring) C.jstring {
    return javaString(env, startCore(goString(env, dataDir), goString(env, cacheDir), goString(env, configJSON)))
}

func startCore(dataDir, cacheDir, configJSON string) (out string) {
    defer func() { if r := recover(); r != nil { out = resultJSON(core.Info{Error: fmt.Sprint("core panic: ", r)}) } }()
    coreMu.Lock()
    defer coreMu.Unlock()
    if running != nil { return resultJSON(running.Info()) }
    var cfg core.Config
    if strings.TrimSpace(configJSON) != "" {
        if err := json.Unmarshal([]byte(configJSON), &cfg); err != nil { return resultJSON(core.Info{Error: "configJson: " + err.Error()}) }
    }
    c, err := core.Start(dataDir, cacheDir, cfg)
    if err != nil { return resultJSON(core.Info{Error: err.Error()}) }
    running = c
    return resultJSON(c.Info())
}

//export Java_dev_margbug_mydouyin_phone_core_CoreBridge_stopCore
func Java_dev_margbug_mydouyin_phone_core_CoreBridge_stopCore(env *C.JNIEnv, this C.jobject) {
    coreMu.Lock(); defer coreMu.Unlock()
    if running != nil { running.Stop(); running = nil }
}

//export Java_dev_margbug_mydouyin_phone_core_CoreBridge_trimMemory
func Java_dev_margbug_mydouyin_phone_core_CoreBridge_trimMemory(env *C.JNIEnv, this C.jobject, level C.jint) {
    coreMu.Lock(); c := running; coreMu.Unlock()
    if c != nil { c.Trim(int(level)) }
}

func main() {}
