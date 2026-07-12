#pragma once
#ifndef _COMMON_H
#define _COMMON_H

/* Error code */
#define S_SUCC								0
#define E_PITCH_BASE						-1000

/// first Used in Sound.h/c
#define E_MEM_ALLOC_MATRIX					(E_PITCH_BASE - 1)
#define E_NO_RIFF_STATEMENT					(E_PITCH_BASE - 2)
#define E_NOT_A_WAV_FILE					(E_PITCH_BASE - 3)
#define E_NO_RIFF_SIZE						(E_PITCH_BASE - 4)
#define E_NO_FILE_TYPE_INFO					(E_PITCH_BASE - 5)
#define E_WRONG_FILE_TYPE_INFO				(E_PITCH_BASE - 6)
#define E_SOUND_CHANNEL_FEW					(E_PITCH_BASE - 7)
#define E_SOUND_CHANNEL_MANY				(E_PITCH_BASE - 8)
#define E_WRONG_SAMPLE_RATE					(E_PITCH_BASE - 9)
#define E_BITS_PER_SAMPLE_FEW				(E_PITCH_BASE - 10)
#define E_BITS_PER_SAMPLE_MANY				(E_PITCH_BASE - 11)
#define E_LOSSY_COMPRESSED_AUDIO			(E_PITCH_BASE - 12)
#define E_UNSUPPORTED_WIN_AUDIO_ENCODING	(E_PITCH_BASE - 13)
#define E_CHUNK_SMALL						(E_PITCH_BASE - 14)
#define E_FOUND_NO_FORMAT_CHUNK				(E_PITCH_BASE - 15)
#define E_FOUND_NO_DATA_CHUNK				(E_PITCH_BASE - 15)
#define E_UNKOWN_ENCODING					(E_PITCH_BASE - 16)
#define E_AUDIO_FILE_SHORT					(E_PITCH_BASE - 17)
#define E_AUDIO_FILE_READING_ERROR			(E_PITCH_BASE - 18)
#define E_OPEN_FILE_ERROR					(E_PITCH_BASE - 19)
#define E_NO_DATA_IN_AUDIO_FILE				(E_PITCH_BASE - 20)
#define E_SAMPLE_FILE_OPEN					(E_PITCH_BASE - 21)
#define E_WINDOW_LEN_LONG					(E_PITCH_BASE - 22)

/// first Used in Sound_to_Pitch.h/c
#define E_MORE_THAN_TWO_CHANNEL				(E_PITCH_BASE - 22)
#define E_MIN_PITCH_LARGE					(E_PITCH_BASE - 23)
#define E_ANALYSIS_WINDOW_SHORT				(E_PITCH_BASE - 24)
#define E_MEM_ALLOC_VECTOR					(E_PITCH_BASE - 25)
#define E_FFT_TABLE_INIT					(E_PITCH_BASE - 26)
#define E_NO_SOUND_SAMPLE					(E_PITCH_BASE - 27)
#define E_SOUND_EXTRACT						(E_PITCH_BASE - 28)
#define E_FILE_OPEN							(E_PITCH_BASE - 29)

//first used in pitch.c/h add by weihli
//#define E_IDENTIFY                          (E_PITCH_BASE - 30)
#define E_PITCH_LEN                         (E_PITCH_BASE  - 30)
#define E_SOUND_LEN                         (E_PITCH_BASE  - 31)

/* Audio encoding format */
#define WAVE_FORMAT_PCM  0x0001
#define WAVE_FORMAT_IEEE_FLOAT  0x0003
#define WAVE_FORMAT_ALAW  0x0006
#define WAVE_FORMAT_MULAW  0x0007
#define WAVE_FORMAT_DVI_ADPCM  0x0011

/* Audio encodings. */
#define Melder_LINEAR_8_SIGNED  1
#define Melder_LINEAR_8_UNSIGNED  2
#define Melder_LINEAR_16_BIG_ENDIAN  3
#define Melder_LINEAR_16_LITTLE_ENDIAN  4
#define Melder_LINEAR_24_BIG_ENDIAN  5
#define Melder_LINEAR_24_LITTLE_ENDIAN  6
#define Melder_LINEAR_32_BIG_ENDIAN  7
#define Melder_LINEAR_32_LITTLE_ENDIAN  8
#define Melder_MULAW  9
#define Melder_ALAW  10
#define Melder_SHORTEN  11
#define Melder_POLYPHONE  12
#define Melder_IEEE_FLOAT_32_BIG_ENDIAN  13
#define Melder_IEEE_FLOAT_32_LITTLE_ENDIAN  14
#define Melder_FLAC_COMPRESSION 15
#define Melder_MPEG_COMPRESSION 16


#endif	//_COMMON_H
