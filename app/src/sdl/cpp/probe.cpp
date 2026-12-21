#include <SDL3/SDL.h>
#include <SDL3/SDL_main.h>
#include <jni.h>

// The Android overlay stays on the UI thread, all SDL calls stay on SDL's thread.
int main(int, char **) {
    SDL_SetHint(SDL_HINT_ANDROID_ALLOW_RECREATE_ACTIVITY, "1");
    SDL_SetHint(SDL_HINT_JOYSTICK_HIDAPI, "1");
    SDL_SetHint(SDL_HINT_JOYSTICK_HIDAPI_XBOX_ONE, "1");
    SDL_SetHint(SDL_HINT_JOYSTICK_HIDAPI_XBOX, "1");
    if (!SDL_Init(SDL_INIT_VIDEO | SDL_INIT_JOYSTICK)) {
        SDL_Log("HYDRA init: %s", SDL_GetError());
        return 1;
    }
    SDL_Window *window = SDL_CreateWindow("HYDRA SDL", 800, 450, SDL_WINDOW_FULLSCREEN);
    JNIEnv *env = static_cast<JNIEnv *>(SDL_GetAndroidJNIEnv());
    jobject activity = static_cast<jobject>(SDL_GetAndroidActivity());
    if (!window || !env || !activity) {
        SDL_Log("HYDRA window: %s", SDL_GetError());
        SDL_Quit();
        return 2;
    }
    jclass clazz = env->GetObjectClass(activity);
    jmethodID render = env->GetMethodID(clazz, "report", "()V");
    SDL_Joystick *stick = nullptr;
    Uint64 next = 0;
    bool running = render != nullptr;
    while (running) {
        SDL_Event event;
        while (SDL_PollEvent(&event)) {
            if (event.type == SDL_EVENT_QUIT || event.type == SDL_EVENT_TERMINATING) running = false;
        }
        if (!running) break;
        if (stick && !SDL_JoystickConnected(stick)) {
            SDL_CloseJoystick(stick);
            stick = nullptr;
        }
        const Uint64 now = SDL_GetTicks();
        if (now >= next) {
            next = now + 50;
            // Opening a matching device may start the Android HID reader.
            int count = 0;
            SDL_JoystickID *ids = SDL_GetJoysticks(&count);
            for (int i = 0; !stick && ids && i < count; ++i) {
                if (SDL_GetJoystickVendorForID(ids[i]) != 0x2ca3 ||
                    SDL_GetJoystickProductForID(ids[i]) != 0x1501) continue;
                SDL_Joystick *candidate = SDL_OpenJoystick(ids[i]);
                if (!candidate) continue;
                if (SDL_GetNumJoystickButtons(candidate) == 16 &&
                    SDL_GetNumJoystickAxes(candidate) == 6 && SDL_GetNumJoystickHats(candidate) == 0) {
                    stick = candidate;
                } else SDL_CloseJoystick(candidate);
            }
            SDL_free(ids);
            env->CallVoidMethod(activity, render);
            if (env->ExceptionCheck()) { env->ExceptionClear(); break; }
        }
        SDL_Delay(5);
    }
    if (stick) SDL_CloseJoystick(stick);
    env->DeleteLocalRef(clazz);
    env->DeleteLocalRef(activity);
    SDL_DestroyWindow(window);
    SDL_Quit();
    return 0;
}
