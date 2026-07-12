#include "Sound.h"
#include "NUMMatrix.h"
#include "NUM.h"
#include <fstream>
#include <istream>
#include <stdlib.h>
using namespace std;

extern double NUMbessel_i0_f (double x);

int Sound::ulaw2linear [] =
      { -32124, -31100, -30076, -29052, -28028, -27004, -25980, -24956,
        -23932, -22908, -21884, -20860, -19836, -18812, -17788, -16764,
        -15996, -15484, -14972, -14460, -13948, -13436, -12924, -12412,
        -11900, -11388, -10876, -10364,  -9852,  -9340,  -8828,  -8316,
         -7932,  -7676,  -7420,  -7164,  -6908,  -6652,  -6396,  -6140,
         -5884,  -5628,  -5372,  -5116,  -4860,  -4604,  -4348,  -4092,
         -3900,  -3772,  -3644,  -3516,  -3388,  -3260,  -3132,  -3004,
         -2876,  -2748,  -2620,  -2492,  -2364,  -2236,  -2108,  -1980,
         -1884,  -1820,  -1756,  -1692,  -1628,  -1564,  -1500,  -1436,
         -1372,  -1308,  -1244,  -1180,  -1116,  -1052,   -988,   -924,
          -876,   -844,   -812,   -780,   -748,   -716,   -684,   -652,
          -620,   -588,   -556,   -524,   -492,   -460,   -428,   -396,
          -372,   -356,   -340,   -324,   -308,   -292,   -276,   -260,
          -244,   -228,   -212,   -196,   -180,   -164,   -148,   -132,
          -120,   -112,   -104,    -96,    -88,    -80,    -72,    -64,
           -56,    -48,    -40,    -32,    -24,    -16,     -8,      0,
         32124,  31100,  30076,  29052,  28028,  27004,  25980,  24956,
         23932,  22908,  21884,  20860,  19836,  18812,  17788,  16764,
         15996,  15484,  14972,  14460,  13948,  13436,  12924,  12412,
         11900,  11388,  10876,  10364,   9852,   9340,   8828,   8316,
          7932,   7676,   7420,   7164,   6908,   6652,   6396,   6140,
          5884,   5628,   5372,   5116,   4860,   4604,   4348,   4092,
          3900,   3772,   3644,   3516,   3388,   3260,   3132,   3004,
          2876,   2748,   2620,   2492,   2364,   2236,   2108,   1980,
          1884,   1820,   1756,   1692,   1628,   1564,   1500,   1436,
          1372,   1308,   1244,   1180,   1116,   1052,    988,    924,
           876,    844,    812,    780,    748,    716,    684,    652,
           620,    588,    556,    524,    492,    460,    428,    396,
           372,    356,    340,    324,    308,    292,    276,    260,
           244,    228,    212,    196,    180,    164,    148,    132,
           120,    112,    104,     96,     88,     80,     72,     64,
            56,     48,     40,     32,     24,     16,      8,      0
       };

short Sound::alaw2linear [] =
{
   -5504,  -5248,  -6016,  -5760,  -4480,  -4224,  -4992,  -4736,
   -7552,  -7296,  -8064,  -7808,  -6528,  -6272,  -7040,  -6784,
   -2752,  -2624,  -3008,  -2880,  -2240,  -2112,  -2496,  -2368,
   -3776,  -3648,  -4032,  -3904,  -3264,  -3136,  -3520,  -3392,
  -22016, -20992, -24064, -23040, -17920, -16896, -19968, -18944,
  -30208, -29184, -32256, -31232, -26112, -25088, -28160, -27136,
  -11008, -10496, -12032, -11520,  -8960,  -8448,  -9984,  -9472,
  -15104, -14592, -16128, -15616, -13056, -12544, -14080, -13568,
    -344,   -328,   -376,   -360,   -280,   -264,   -312,   -296,
    -472,   -456,   -504,   -488,   -408,   -392,   -440,   -424,
     -88,    -72,   -120,   -104,    -24,     -8,    -56,    -40,
    -216,   -200,   -248,   -232,   -152,   -136,   -184,   -168,
   -1376,  -1312,  -1504,  -1440,  -1120,  -1056,  -1248,  -1184,
   -1888,  -1824,  -2016,  -1952,  -1632,  -1568,  -1760,  -1696,
    -688,   -656,   -752,   -720,   -560,   -528,   -624,   -592,
    -944,   -912,  -1008,   -976,   -816,   -784,   -880,   -848,
    5504,   5248,   6016,   5760,   4480,   4224,   4992,   4736,
    7552,   7296,   8064,   7808,   6528,   6272,   7040,   6784,
    2752,   2624,   3008,   2880,   2240,   2112,   2496,   2368,
    3776,   3648,   4032,   3904,   3264,   3136,   3520,   3392,
   22016,  20992,  24064,  23040,  17920,  16896,  19968,  18944,
   30208,  29184,  32256,  31232,  26112,  25088,  28160,  27136,
   11008,  10496,  12032,  11520,   8960,   8448,   9984,   9472,
   15104,  14592,  16128,  15616,  13056,  12544,  14080,  13568,
     344,    328,    376,    360,    280,    264,    312,    296,
     472,    456,    504,    488,    408,    392,    440,    424,
      88,     72,    120,    104,     24,      8,     56,     40,
     216,    200,    248,    232,    152,    136,    184,    168,
    1376,   1312,   1504,   1440,   1120,   1056,   1248,   1184,
    1888,   1824,   2016,   1952,   1632,   1568,   1760,   1696,
     688,    656,    752,    720,    560,    528,    624,    592,
     944,    912,   1008,    976,    816,    784,    880,    848
};

Sound::Sound()
{
	m_dXmin		= 0.0;
	m_dXmax		= 0.0;
	m_lNx		= 0;
	m_dDx		= 0.0;
	m_dX1		= 0.0;

	m_dYmin		= 0.0;
	m_dYmax		= 0.0;
	m_lNy		= 0;
	m_dDy		= 0.0;
	m_dY1		= 0.0;

	m_Z			= NULL;
}

Sound::~Sound()
{
	Free_matrix(1, 1);
}

int Sound::Sound_create(long numberOfChannels, double xmin, double xmax, long nx, double dx, double x1)
{
	int ret = 0;

	m_dXmin = xmin;
	m_dXmax = xmax;
	m_lNx = nx;
	m_dDx = dx;
	m_dX1 = x1;

	m_dYmin = 1.0;
	m_dYmax = (double)numberOfChannels;
	m_lNy = numberOfChannels;
	m_dDy = 1.0;
	m_dY1 = 1.0;

	if( (ret = Alloc_matrix(1, m_lNy, 1, m_lNx)) != S_SUCC )
		return ret;
	return S_SUCC;
}

int Sound::Sound_createSimple(long numberOfChannels, double duration, double samplingFrequency)
{
	int ret = 0;
	if( (ret = Sound_create(numberOfChannels, 0.0, duration, floor (duration * samplingFrequency + 0.5),
		1 / samplingFrequency, 0.5 / samplingFrequency)) != S_SUCC)
		return ret;
	return S_SUCC;
}

int Sound::Alloc_matrix(long row1, long row2, long col1, long col2)
{
	//int ret = 0;
	long i;
	long nrow = row2 - row1 + 1;
	long ncol = col2 - col1 + 1;
	long colSize = ncol * sizeof(double);
	char **result, **dum;

	assert( sizeof(char) == 1);
	for(;;)
	{
		if( !( result = (char **)malloc( nrow * sizeof (char *) ) ) )
			return E_MEM_ALLOC_MATRIX;

		if( result -= row1) break;
		(void)realloc(result + row1, 1);
	}

	for(;;)
	{
		if( !( result[row1] = (char *)calloc( nrow * ncol, sizeof(double) ) ) )
		{
			dum = result + row1;
			free(dum);
			return E_MEM_ALLOC_MATRIX;
		}

		if( result[row1] -= col1 * sizeof(double) ) break;
		(void)realloc(result[row1] + col1 * sizeof(double), 1);
	}

	for (i = row1 + 1; i <= row2; i++) result [i] = result [i - 1] + colSize;
	m_Z = (double **)result;
	result = NULL;

	return S_SUCC;
}

int Sound::Free_matrix(long row1, long col1)
{
	if( m_Z != NULL )
	{
		//char *dum1;
		//char **dum2;
		if( *m_Z )
		{
			//char *dum1;
			char * dum1 = ((char **) m_Z) [row1] + col1 * sizeof(double);
			free(dum1);
			dum1 = NULL;
		}

		char ** dum2 = (char **) m_Z + row1;
		free(dum2);
		dum2 = NULL;
	}
	return S_SUCC;
}

int Sound::Sampled_shortTermAnalysis(double windowDuration, double timeStep, long *numberOfFrames, double *firstTime)
{
	double myDuration, thyDuration, ourMidTime;
	assert (windowDuration > 0.0);
	assert (timeStep > 0.0);
	myDuration = m_dDx * m_lNx;
	if (windowDuration > myDuration)
		return E_WINDOW_LEN_LONG;
	*numberOfFrames = floor ((myDuration - windowDuration) / timeStep) + 1;
	assert (*numberOfFrames >= 1);
	ourMidTime = m_dX1 - 0.5 * m_dDx + 0.5 * myDuration;
	thyDuration = *numberOfFrames * timeStep;
	*firstTime = ourMidTime - 0.5 * thyDuration + 0.5 * timeStep;

	return S_SUCC;
}

int Sound::Sound_readFromSoundFile(const char * szSoundFile)
{
	int ret;
	int numberOfChannels, encoding, fileType;
	double sampleRate;
	long startOfData, numberOfSamples;
	FILE *f = NULL;
	f = fopen(szSoundFile, "rb");
	if( f == NULL )
		return E_OPEN_FILE_ERROR;
	fileType = Melder_checkWavFile(f, & numberOfChannels, & encoding, & sampleRate, & startOfData, & numberOfSamples);
	if(fileType != S_SUCC)
	{
		fclose(f);
		return fileType;
	}
	/* Start from beginning of Data Chunk. */
	if (fseek (f, startOfData, SEEK_SET) == EOF)
	{
		fclose(f);
		return E_NO_DATA_IN_AUDIO_FILE;
	}
	ret = Sound_createSimple (numberOfChannels, numberOfSamples / sampleRate, sampleRate);
	if(ret != S_SUCC)
	{
		fclose(f);
		return ret;
	}
	ret = Melder_readAudioToFloat(f, numberOfChannels, encoding, m_Z[1], numberOfChannels == 1 ? NULL : m_Z[2], numberOfSamples);
	if(ret != S_SUCC)
	{
		fclose(f);
		return ret;
	}
	fclose(f);
	return S_SUCC;
}

int Sound::Melder_checkWavFile(FILE *f, int *numberOfChannels, int *encoding,
							   double *sampleRate, long *startOfData, long *numberOfSamples)
{
	char data [8], chunkID [4];
	int formatChunkPresent = false, dataChunkPresent = false, numberOfBitsPerSamplePoint = -1;
	long chunkSize, dataChunkSize = -1, i;

	if (fread (data, 1, 4, f) < 4) return E_NO_RIFF_STATEMENT;
	if (strncmp (data, "RIFF", 4)) return E_NOT_A_WAV_FILE;
	if (fread (data, 1, 4, f) < 4) return E_NO_RIFF_SIZE;
	if (fread (data, 1, 4, f) < 4) return E_NO_FILE_TYPE_INFO;
	if (strncmp (data, "WAVE", 4) && strncmp (data, "CDDA", 4)) return E_WRONG_FILE_TYPE_INFO;

	/* Search for Format Chunk and Data Chunk. */

	while (fread (chunkID, 1, 4, f) == 4)
	{
		chunkSize = bingeti4LE (f);
		if (!strncmp (chunkID, "fmt ", 4))
		{
			/*
			 * Found a Format Chunk.
			 */
			int winEncoding = bingeti2LE (f);
			formatChunkPresent = true;
			*numberOfChannels = bingeti2LE (f);
			if (*numberOfChannels < 1) return E_SOUND_CHANNEL_FEW;
			if (*numberOfChannels > 2) return E_SOUND_CHANNEL_MANY;
			*sampleRate = (double) bingeti4LE (f);
			if (*sampleRate <= 0.0) return E_WRONG_SAMPLE_RATE;
			(void) bingeti4LE (f);   /* avgBytesPerSec */
			(void) bingeti2LE (f);   /* blockAlign */
			numberOfBitsPerSamplePoint = bingeti2LE (f);
			if (numberOfBitsPerSamplePoint == 0) numberOfBitsPerSamplePoint = 16;   /* Default. */
			else if (numberOfBitsPerSamplePoint < 4) return E_BITS_PER_SAMPLE_FEW;
			else if (numberOfBitsPerSamplePoint > 32) return E_BITS_PER_SAMPLE_MANY;

			switch (winEncoding)
			{
			case WAVE_FORMAT_PCM:
				*encoding =
					numberOfBitsPerSamplePoint > 24 ? Melder_LINEAR_32_LITTLE_ENDIAN :
					numberOfBitsPerSamplePoint > 16 ? Melder_LINEAR_24_LITTLE_ENDIAN :
					numberOfBitsPerSamplePoint > 8 ? Melder_LINEAR_16_LITTLE_ENDIAN :
					Melder_LINEAR_8_UNSIGNED;
				break;
			case WAVE_FORMAT_IEEE_FLOAT:
				*encoding = Melder_IEEE_FLOAT_32_LITTLE_ENDIAN;
				break;
			case WAVE_FORMAT_ALAW:
				*encoding = Melder_ALAW;
				break;
			case WAVE_FORMAT_MULAW:
				*encoding = Melder_MULAW;
				break;
			case WAVE_FORMAT_DVI_ADPCM:
				return E_LOSSY_COMPRESSED_AUDIO;
			default:
				return E_UNSUPPORTED_WIN_AUDIO_ENCODING;
			}

			for (i = 17; i <= chunkSize; i ++)
				if (fread (data, 1, 1, f) < 1) return E_CHUNK_SMALL;
		}
		else if (!strncmp (chunkID, "data", 4))
		{
			/*
			 * Found a Data Chunk.
			 */
			dataChunkPresent = true;
			dataChunkSize = chunkSize;
			*startOfData = ftell (f);
			// OPTIMIZATION: do not read the whole data chunk if we have already read the format chunk
			if (formatChunkPresent) break;
			else
			{
				for (i = 1; i <= chunkSize; i ++)
					if (fread (data, 1, 1, f) < 1) return E_CHUNK_SMALL;
			}
		}
		else
		{
			/* Ignore other chunks. */
			for (i = 1; i <= chunkSize; i ++)
				if (fread (data, 1, 1, f) < 1) return E_CHUNK_SMALL;
		}
	}

	if (! formatChunkPresent) return E_FOUND_NO_FORMAT_CHUNK;
	if (! dataChunkPresent) return E_FOUND_NO_DATA_CHUNK;
	assert (numberOfBitsPerSamplePoint != -1 && dataChunkSize != -1);
	*numberOfSamples = dataChunkSize / *numberOfChannels / ((numberOfBitsPerSamplePoint + 7) / 8);

	return S_SUCC;
}

int Sound::Melder_readAudioToFloat(FILE *f, int numberOfChannels, int encoding,
								   double *leftBuffer, double *rightBuffer, long numberOfSamples)
{
	long i;
	int readEverything = 0;
	// the "double" size checks the Melder_LINEAR_16 memory reuse trick
	assert (sizeof (char) == 1 && sizeof (short) == 2 && sizeof (double) == 8);

	switch (encoding)
	{
	case Melder_LINEAR_8_UNSIGNED:
		if (numberOfChannels == 1)
			for (i = 1; i <= numberOfSamples; i ++)
				leftBuffer [i] = bingetu1 (f) * (1.0f / 128) - 1.0f;
		else if (rightBuffer)
			for (i = 1; i <= numberOfSamples; i ++)
			{
				leftBuffer [i] = bingetu1 (f) * (1.0f / 128) - 1.0f;
				rightBuffer [i] = bingetu1 (f) * (1.0f / 128) - 1.0f;
			}
		else
			for (i = 1; i <= numberOfSamples; i ++)
			{
				int left = bingetu1 (f);
				int right = bingetu1 (f);
				leftBuffer [i] = (left + right) * (1.0f / 256) - 0.5f;
			}
		break;
	case Melder_LINEAR_16_LITTLE_ENDIAN:
		if (numberOfChannels == 1)
		{
			/* memory reuse: in bottom quarter */
			unsigned char *bytes = (unsigned char *) & leftBuffer [numberOfSamples + 1] - numberOfSamples * 2;
			fread (bytes, 1, numberOfSamples * 2, f);
			for (i = 1; i <= numberOfSamples; i ++)
			{
				unsigned char byte1 = * bytes ++, byte2 = * bytes ++;
				long value = (signed short) (((unsigned short) byte2 << 8) | (unsigned short) byte1);
				leftBuffer [i] = value * (1.0f / 32768);
			}
		}
		else if (rightBuffer)
		{
			// memory reuse: in bottom half
			unsigned char *bytes = (unsigned char *) & leftBuffer [numberOfSamples + 1] - numberOfSamples * 4;
			fread (bytes, 1, numberOfSamples * 4, f);
			for (i = 1; i <= numberOfSamples; i ++)
			{
				unsigned char byte1 = * bytes ++, byte2 = * bytes ++, byte3 = * bytes ++, byte4 = * bytes ++;
				long left = (signed short) (((unsigned short) byte2 << 8) | (unsigned short) byte1);
				long right = (signed short) (((unsigned short) byte4 << 8) | (unsigned short) byte3);
				leftBuffer [i] = left * (1.0f / 32768);
				rightBuffer [i] = right * (1.0f / 32768);
			}
		}
		else
		{
			// memory reuse: in bottom half
			unsigned char *bytes = (unsigned char *) & leftBuffer [numberOfSamples + 1] - numberOfSamples * 4;
			fread (bytes, 1, numberOfSamples * 4, f);
			for (i = 1; i <= numberOfSamples; i ++)
			{
				unsigned char byte1 = * bytes ++, byte2 = * bytes ++, byte3 = * bytes ++, byte4 = * bytes ++;
				long left = (signed short) (((unsigned short) byte2 << 8) | (unsigned short) byte1);
				long right = (signed short) (((unsigned short) byte4 << 8) | (unsigned short) byte3);
				leftBuffer [i] = (left + right) * (1.0f / 65536);
			}
		}
		break;
	case Melder_LINEAR_24_LITTLE_ENDIAN:
		if (numberOfChannels == 1)
			for (i = 1; i <= numberOfSamples; i ++)
				leftBuffer [i] = bingeti3LE (f) * (1.0f / 8388608);
		else if (rightBuffer)
		{
			for (i = 1; i <= numberOfSamples; i ++)
			{
				leftBuffer [i] = bingeti3LE (f) * (1.0f / 8388608);
				rightBuffer [i] = bingeti3LE (f) * (1.0f / 8388608);
			}
		}
		else
		{
			for (i = 1; i <= numberOfSamples; i ++)
			{
				long left = bingeti3LE (f), right = bingeti3LE (f);
				leftBuffer [i] = (left + right) * (1.0f / 16777216);
			}
		}
		break;
	case Melder_LINEAR_32_LITTLE_ENDIAN:
		if (numberOfChannels == 1)
			for (i = 1; i <= numberOfSamples; i ++)
				leftBuffer [i] = bingeti4LE (f) * (1.0f / 32768 / 65536);
		else if (rightBuffer)
			for (i = 1; i <= numberOfSamples; i ++)
			{
				leftBuffer [i] = bingeti4LE (f) * (1.0f / 32768 / 65536);
				rightBuffer [i] = bingeti4LE (f) * (1.0f / 32768 / 65536);
			}
		else
			for (i = 1; i <= numberOfSamples; i ++)
			{
				long left = bingeti4LE (f), right = bingeti4LE (f);
				leftBuffer [i] = (left + right) * (1.0f / 65536 / 65536);
			}
		break;
	case Melder_IEEE_FLOAT_32_LITTLE_ENDIAN:
		if (numberOfChannels == 1)
			for (i = 1; i <= numberOfSamples; i ++)
				leftBuffer [i] = bingetr4LE (f);
		else if (rightBuffer)
			for (i = 1; i <= numberOfSamples; i ++)
			{
				leftBuffer [i] = bingetr4LE (f);
				rightBuffer [i] = bingetr4LE (f);
			}
		else
			for (i = 1; i <= numberOfSamples; i ++)
			{
				double left = bingetr4LE (f), right = bingetr4LE (f);
				leftBuffer [i] = (left + right) * 0.5;
			}
		break;
	case Melder_MULAW:
		if (numberOfChannels == 1)
			for (i = 1; i <= numberOfSamples; i ++)
				leftBuffer [i] = ulaw2linear [bingetu1 (f)] * (1.0f / 32768);
		else if (rightBuffer)
			for (i = 1; i <= numberOfSamples; i ++)
			{
				leftBuffer [i] = ulaw2linear [bingetu1 (f)] * (1.0f / 32768);
				rightBuffer [i] = ulaw2linear [bingetu1 (f)] * (1.0f / 32768);
			}
		else
			for (i = 1; i <= numberOfSamples; i ++)
			{
				long left = ulaw2linear [bingetu1 (f)], right = ulaw2linear [bingetu1 (f)];
				leftBuffer [i] = (left + right) * (1.0f / 65536);
			}
		break;
	case Melder_ALAW:
		if (numberOfChannels == 1)
			for (i = 1; i <= numberOfSamples; i ++)
				leftBuffer [i] = alaw2linear [bingetu1 (f)] * (1.0f / 32768);
		else if (rightBuffer)
			for (i = 1; i <= numberOfSamples; i ++)
			{
				leftBuffer [i] = alaw2linear [bingetu1 (f)] * (1.0f / 32768);
				rightBuffer [i] = alaw2linear [bingetu1 (f)] * (1.0f / 32768);
			}
		else
			for (i = 1; i <= numberOfSamples; i ++)
			{
				long left = alaw2linear [bingetu1 (f)], right = alaw2linear [bingetu1 (f)];
				leftBuffer [i] = (left + right) * (1.0f / 65536);
			}
		break;
	default:
		return E_UNKOWN_ENCODING;
	}
	readEverything = 1;
	if (! readEverything) return E_AUDIO_FILE_SHORT;
	if (ferror (f)) return E_AUDIO_FILE_READING_ERROR;
	return S_SUCC;
}

int Sound::Save(const char * szSampleFile)
{
	ofstream out;
	out.open(szSampleFile);
	if( !out.is_open() )
		return E_SAMPLE_FILE_OPEN;
	out << m_dXmin << ' ' << m_dXmax << ' ' << m_lNx << ' ' << m_dDx << ' ' << m_dX1 << endl;
	out << m_dYmin << ' ' << m_dYmax << ' ' << m_lNy << ' ' << m_dDy << ' ' << m_dY1 << endl;
	for(long i = 1; i <= m_lNy; i++)
	{
		out << endl;
		for(long j = 1; j <= m_lNx; j++)
		{
			out << m_Z[i][j];
			if( (j % 10) == 0)
				out << endl;
			else out << ' ';
		}
	}
	return S_SUCC;
}

void Sound::Sound_multiplyByWindow(enum kSound_windowShape windowShape)
{
	for (long channel = 1; channel <= m_lNy; channel ++)
	{
		long i, n = m_lNx;
		double *amp = m_Z [channel];
		double imid, edge, onebyedge1, factor;
		switch (windowShape)
		{
			case kSound_windowShape_RECTANGULAR:
				;
			break;
			case kSound_windowShape_TRIANGULAR:   /* "Bartlett" */
				for (i = 1; i <= n; i ++) { double phase = (double) i / n;   /* 0..1 */
					amp [i] *= 1.0 - fabs ((2.0 * phase - 1.0)); }
			break;
			case kSound_windowShape_PARABOLIC:   /* "Welch" */
				for (i = 1; i <= n; i ++) { double phase = (double) i / n;
					amp [i] *= 1.0 - (2.0 * phase - 1.0) * (2.0 * phase - 1.0); }
			break;
			case kSound_windowShape_HANNING:
				for (i = 1; i <= n; i ++) { double phase = (double) i / n;
					amp [i] *= 0.5 * (1.0 - cos (2.0 * NUMpi * phase)); }
			break;
			case kSound_windowShape_HAMMING:
				for (i = 1; i <= n; i ++) { double phase = (double) i / n;
					amp [i] *= 0.54 - 0.46 * cos (2.0 * NUMpi * phase); }
			break;
			case kSound_windowShape_GAUSSIAN_1:
				imid = 0.5 * (n + 1), edge = exp (-3.0), onebyedge1 = 1 / (1.0 - edge);   /* -0.5..+0.5 */
				for (i = 1; i <= n; i ++) { double phase = ((double) i - imid) / n;
					amp [i] *= (exp (-12.0 * phase * phase) - edge) * onebyedge1; }
			break;
			case kSound_windowShape_GAUSSIAN_2:
				imid = 0.5 * (double) (n + 1), edge = exp (-12.0), onebyedge1 = 1 / (1.0 - edge);
				for (i = 1; i <= n; i ++) { double phase = ((double) i - imid) / n;
					amp [i] *= (exp (-48.0 * phase * phase) - edge) * onebyedge1; }
			break;
			case kSound_windowShape_GAUSSIAN_3:
				imid = 0.5 * (double) (n + 1), edge = exp (-27.0), onebyedge1 = 1 / (1.0 - edge);
				for (i = 1; i <= n; i ++) { double phase = ((double) i - imid) / n;
					amp [i] *= (exp (-108.0 * phase * phase) - edge) * onebyedge1; }
			break;
			case kSound_windowShape_GAUSSIAN_4:
				imid = 0.5 * (double) (n + 1), edge = exp (-48.0), onebyedge1 = 1 / (1.0 - edge);
				for (i = 1; i <= n; i ++) { double phase = ((double) i - imid) / n;
					amp [i] *= (exp (-192.0 * phase * phase) - edge) * onebyedge1; }
			break;
			case kSound_windowShape_GAUSSIAN_5:
				imid = 0.5 * (double) (n + 1), edge = exp (-75.0), onebyedge1 = 1 / (1.0 - edge);
				for (i = 1; i <= n; i ++) { double phase = ((double) i - imid) / n;
					amp [i] *= (exp (-300.0 * phase * phase) - edge) * onebyedge1; }
			break;
			case kSound_windowShape_KAISER_1:
				imid = 0.5 * (double) (n + 1);
				factor = 1 / NUMbessel_i0_f (2 * NUMpi);
				for (i = 1; i <= n; i ++) { double phase = 2 * ((double) i - imid) / n;   /* -1..+1 */
					double root = 1 - phase * phase;
					amp [i] *= root <= 0.0 ? 0.0 : factor * NUMbessel_i0_f (2 * NUMpi * sqrt (root)); }
			break;
			case kSound_windowShape_KAISER_2:
				imid = 0.5 * (double) (n + 1);
				factor = 1 / NUMbessel_i0_f (2 * NUMpi * NUMpi + 0.5);
				for (i = 1; i <= n; i ++) { double phase = 2 * ((double) i - imid) / n;   /* -1..+1 */
					double root = 1 - phase * phase;
					amp [i] *= root <= 0.0 ? 0.0 : factor * NUMbessel_i0_f ((2 * NUMpi * NUMpi + 0.5) * sqrt (root)); }
			break;
			default:
			break;
		}
	}
}

int Sound::Sound_extractPart(Sound *pSource, double t1, double t2, enum kSound_windowShape windowShape, double relativeWidth, bool preserveTimes)
{
	int ret;
	long ix1, ix2;
	/*
	 * We do not clip to the Sound's time domain.
	 * Any samples outside it are taken to be zero.
	 */

	/*
	 * Autowindow.
	 */
	if (t1 == t2) { t1 = pSource->GetXmin(); t2 = pSource->GetXmax(); };
	/*
	 * Allow window tails outside specified domain.
	 */
	if (relativeWidth != 1.0)
	{
		double margin = 0.5 * (relativeWidth - 1) * (t2 - t1);
		t1 -= margin;
		t2 += margin;
	}
	/*
	 * Determine index range. We use all the real or virtual samples that fit within [t1..t2].
	 */
	ix1 = 1 + (long) ceil ((t1 - pSource->GetX1()) / pSource->GetDx());
	ix2 = 1 + (long) floor ((t2 - pSource->GetX1()) / pSource->GetDx());
	if (ix2 < ix1) return E_NO_SOUND_SAMPLE;
	/*
	 * Create sound, optionally shifted to [0..t2-t1].
	 */
	if( (ret = Sound_create(pSource->GetNy(), t1, t2, ix2 - ix1 + 1, pSource->GetDx(), pSource->GetX1() + (ix1 - 1) * pSource->GetDx())) != S_SUCC )
		return ret;
	if (! preserveTimes) { m_dXmin = 0.0; m_dXmax -= t1; m_dX1 -= t1; }
	/*
	 * Copy only *real* samples into the new sound.
	 * The *virtual* samples will remain at zero.
	 */
	for (long channel = 1; channel <= pSource->GetNy(); channel ++)
	{
		NUMMatrix::CopyElements_vector(sizeof(double), pSource->GetChannelPtr(channel), m_Z [channel] + 1 - ix1,
			( ix1 < 1 ? 1 : ix1 ), ( ix2 > pSource->GetNx() ? pSource->GetNx() : ix2 ));
	}
	/*
	 * Multiply by a window that extends throughout the target domain.
	 */
	Sound_multiplyByWindow (windowShape);

	return S_SUCC;
}

long Sound::bingeti3LE(FILE *f)
{
	unsigned long result;
	unsigned char bytes [3];
	fread (bytes, 1, 3, f);
	result =
		((unsigned long) bytes [2] << 16) |
		((unsigned long) bytes [1] << 8) | (unsigned long) bytes [0];
	if ((bytes [2] & 128) != 0)
		result |= 0xFF000000;
	return result;
}

double Sound::bingetr4LE(FILE *f)
{
	float x;
	fread(&x, 4, 1, f);
	return x;
}

unsigned int Sound::bingetu1(FILE *f)
{
	return (unsigned char) getc (f);
}

long Sound::bingeti4LE(FILE *f)
{
	//long l;
	int l;
	fread(&l, 4, 1, f);
	return l;
}

int Sound::bingeti2LE(FILE *f)
{
	short s;
	fread(&s, 2, 1, f);
	return s;
}
