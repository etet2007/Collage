#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <stdint.h>
#include <setjmp.h>
#include <unistd.h>
#include <jpeglib.h>

typedef struct {
    struct jpeg_error_mgr base;
    jmp_buf jump;
    char message[JMSG_LENGTH_MAX];
} Error;
typedef struct {
    struct jpeg_compress_struct jpeg;
    Error error;
    FILE *file;
    JSAMPLE *rgb;
    jint *argb;
    int width;
    int failed;
    int finished;
} Writer;

static void io_exception(JNIEnv *env, const char *message) {
    jclass type = (*env)->FindClass(env, "java/io/IOException");
    if (type) (*env)->ThrowNew(env, type, message);
}
static void jpeg_error(j_common_ptr jpeg) {
    Error *error = (Error *)jpeg->err;
    (*jpeg->err->format_message)(jpeg, error->message);
    longjmp(error->jump, 1);
}
static void destroy(Writer *writer) {
    if (!writer) return;
    jpeg_destroy_compress(&writer->jpeg);
    if (writer->file) fclose(writer->file);
    free(writer->rgb);
    free(writer->argb);
    free(writer);
}
JNIEXPORT jlong JNICALL
Java_com_pinhaokan_collage_JpegWriter_create(JNIEnv *env, jclass clazz, jint fd, jint width, jint height, jint quality) {
    (void)clazz;
    if (width <= 0 || height <= 0 || width > JPEG_MAX_DIMENSION || height > JPEG_MAX_DIMENSION) {
        io_exception(env, "JPEG尺寸超出范围，请分批拼接"); return 0;
    }
    Writer *writer = calloc(1, sizeof(Writer));
    if (!writer) {io_exception(env, "JPEG编码内存不足"); return 0;}
    writer->jpeg.err = jpeg_std_error(&writer->error.base);
    writer->error.base.error_exit = jpeg_error;
    if (setjmp(writer->error.jump)) {
        io_exception(env, writer->error.message); destroy(writer); return 0;
    }
    jpeg_create_compress(&writer->jpeg);
    int own_fd = dup(fd);
    if (own_fd < 0) {io_exception(env, "无法打开JPEG目标文件"); destroy(writer); return 0;}
    writer->file = fdopen(own_fd, "wb");
    if (!writer->file) {close(own_fd); io_exception(env, "无法写入JPEG目标文件"); destroy(writer); return 0;}
    writer->width = width;
    writer->rgb = malloc((size_t)width * 3);
    writer->argb = malloc((size_t)width * sizeof(jint));
    if (!writer->rgb || !writer->argb) {io_exception(env, "JPEG编码内存不足"); destroy(writer); return 0;}
    jpeg_stdio_dest(&writer->jpeg, writer->file);
    writer->jpeg.image_width = width;
    writer->jpeg.image_height = height;
    writer->jpeg.input_components = 3;
    writer->jpeg.in_color_space = JCS_RGB;
    jpeg_set_defaults(&writer->jpeg);
    jpeg_set_quality(&writer->jpeg, quality, TRUE);
    // 4:4:4 preserves full chroma resolution. Single-pass baseline avoids a
    // height-dependent full-image coefficient buffer required by optimization.
    for (int i = 0; i < 3; i++) {
        writer->jpeg.comp_info[i].h_samp_factor = 1;
        writer->jpeg.comp_info[i].v_samp_factor = 1;
    }
    writer->jpeg.optimize_coding = FALSE;
    writer->jpeg.dct_method = JDCT_ISLOW;
    jpeg_start_compress(&writer->jpeg, TRUE);
    return (jlong)(intptr_t)writer;
}
JNIEXPORT void JNICALL
Java_com_pinhaokan_collage_JpegWriter_write(JNIEnv *env, jclass clazz, jlong handle, jintArray pixels) {
    (void)clazz;
    Writer *writer = (Writer *)(intptr_t)handle;
    if (!writer || writer->failed || writer->finished || writer->jpeg.next_scanline >= writer->jpeg.image_height
        || !pixels || (*env)->GetArrayLength(env, pixels) != writer->width) {
        io_exception(env, "JPEG行尺寸或状态无效"); return;
    }
    (*env)->GetIntArrayRegion(env, pixels, 0, writer->width, writer->argb);
    if ((*env)->ExceptionCheck(env)) return;
    for (int x = 0; x < writer->width; x++) {
        uint32_t value = (uint32_t)writer->argb[x];
        unsigned alpha = value >> 24;
        for (int c = 0; c < 3; c++) {
            unsigned channel = (value >> (16 - c * 8)) & 255;
            // JPEG has no alpha channel. Composite any transparent pixel on white.
            writer->rgb[x * 3 + c] = (JSAMPLE)((channel * alpha + 255 * (255 - alpha) + 127) / 255);
        }
    }
    if (setjmp(writer->error.jump)) {writer->failed = 1; io_exception(env, writer->error.message); return;}
    JSAMPROW row = writer->rgb;
    if (jpeg_write_scanlines(&writer->jpeg, &row, 1) != 1) {
        writer->failed = 1; io_exception(env, "JPEG行写入失败");
    }
}
JNIEXPORT void JNICALL
Java_com_pinhaokan_collage_JpegWriter_complete(JNIEnv *env, jclass clazz, jlong handle) {
    (void)clazz;
    Writer *writer = (Writer *)(intptr_t)handle;
    if (!writer || writer->failed || writer->finished || writer->jpeg.next_scanline != writer->jpeg.image_height) {
        io_exception(env, "JPEG未写完，已停止保存"); return;
    }
    if (setjmp(writer->error.jump)) {writer->failed = 1; io_exception(env, writer->error.message); return;}
    jpeg_finish_compress(&writer->jpeg);
    int status = fclose(writer->file);
    writer->file = NULL;
    if (status != 0) {writer->failed = 1; io_exception(env, "JPEG文件写入失败，请检查存储空间"); return;}
    writer->finished = 1;
}
JNIEXPORT void JNICALL
Java_com_pinhaokan_collage_JpegWriter_dispose(JNIEnv *env, jclass clazz, jlong handle) {
    (void)env; (void)clazz;
    destroy((Writer *)(intptr_t)handle);
}
