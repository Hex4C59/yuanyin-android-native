/* Sound.h
** Transform from Sound.h/c in Praat 5.0.20
** In praat Sound inherits from Vector, and Vector inherits from Matrix
**
**
** A Sound is a sampled signal, not quantized
**
**
** Author: Chunming Wei
** Data: 2008.04.29, created
** CCNT lab ZJU
*/

#pragma once
//#include "Sampled.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <assert.h>
#include "Common.h"

enum kSound_windowShape
{
	kSound_windowShape_RECTANGULAR, //矩形
	kSound_windowShape_TRIANGULAR,  //三角形
	kSound_windowShape_PARABOLIC,   //抛物线
	kSound_windowShape_HANNING,    //汉宁窗
	kSound_windowShape_HAMMING,   //海明窗
	kSound_windowShape_GAUSSIAN_1, //高斯1
	kSound_windowShape_GAUSSIAN_2, //高斯2
	kSound_windowShape_GAUSSIAN_3, //高斯3
	kSound_windowShape_GAUSSIAN_4, //高斯4
	kSound_windowShape_GAUSSIAN_5, //高斯5
	kSound_windowShape_KAISER_1,  //KAISER窗1
	kSound_windowShape_KAISER_2  //KAISER窗2
};

class Sound
{
private:
	double		m_dXmin;	// Start time (seconds).开始时间
	double		m_dXmax;	// End time (seconds).结束时间
	long		m_lNx;		// Number of samples.采样量
	double		m_dDx;		// Sampling period (seconds).采样周期
	double		m_dX1;		// Time of first sample (seconds). 第一个采样的时间

	double		m_dYmin;	//ymin == 1 Left or only channel.
	double		m_dYmax;	// Right or only channels.
	long		m_lNy;		// Number of channels. 通道数
	double		m_dDy;		//	dy == 1; y1 == 1  // y is channel number (1 = left or mono; 2 = right).
	double		m_dY1;

	double **	m_Z;		//z [i] [...]       // Amplitude.幅值

	static int ulaw2linear [];	//u-law to linear table
	static short alaw2linear[];	//a-law to linear table

public:
	//default construction
	Sound(void);
	//defualt destruction
	~Sound(void);
	///virtual method inherits from Sampled
	//virtual double getValueAtSample(long isamp, long ilevel, int unit);

	/*
	Function:
		return a new silent Sound, or NULL if out of memory.
	Preconditions:
		xmax > xmin;
		nx >= 1;
		dx > 0.0;
	Postconditions:
		thy xmin == xmin;
		thy xmax == xmax;
		thy nx == nx;
		thy dx == dx;
		thy x1 == x1;
		thy ymin = 1.0;
		thy ymax = numberOfChannels;
		thy ny = numberOfChannels;
		thy dx = 1.0;
		thy x1 = 1.0;
		thy z [i] [1..nx] == 0.0;
	*/
	int Sound_create (long numberOfChannels, double xmin, double xmax, long nx, double dx, double x1);

	/*
		Function:
			return a new silent Sound, or NULL if out of memory.
		Preconditions:
			duration > 0.0;
			samplingFrequency > 0.0;
		Postconditions:
			thy xmin == 0.0;
			thy xmax == duration;
			thy nx == floor (duration * samplingFrequency + 0.5);
			thy dx == 1 / samplingFrequency;
			thy x1 == 0.5 * thy dx;		// Centre of first sampling period.
			thy ymin = 1.0;
			thy ymax = numberOfChannels;
			thy ny = numberOfChannels;
			thy dx = 1.0;
			thy x1 = 1.0;
			thy z [i] [1..nx] == 0.0;
	*/
	int Sound_createSimple (long numberOfChannels, double duration, double samplingFrequency);

	/*
		Function:
			how to put as many analysis windows of length 'windowDuration' as possible into my duration,
			when they are equally spaced by 'timeStep'.
		Input arguments:
			windowDuration:
				the duration of the analysis window, in seconds.
			timeStep:
				the time step, in seconds.
		Output arguments:
			numberOfFrames:
				at least 1 (if no failure); equals floor ((nx * dx - windowDuration) / timeStep) + 1.
			firstTime:
				the centre of the first frame, in seconds.
		Return value:
			1 = OK, 0 = failure.
		Failures:
			Window longer than signal.
		Postconditions:
			the frames are divided symmetrically over my defined domain,
			which is [x1 - dx/2, x[nx] + dx/2], where x[nx] == x1 + (nx - 1) * dx.
			All analysis windows will fit into this domain.
		Usage:
			the resulting Sampled (analysis sequence, e.g., Pitch, Formant, Spectrogram, etc.)
			will have the following attributes:
				result -> xmin == my xmin;   // Copy logical domain.
				result -> xmax == my xmax;
				result -> nx == numberOfFrames;
				result -> dx == timeStep;
				result -> x1 == firstTime;
	*/
	int Sampled_shortTermAnalysis (double windowDuration, double timeStep, long *numberOfFrames, double *firstTime);

	/// Read a sound file, AIFF, WAV, NeXT/Sun, or NIST
	/// @param szSoundFile - [in] sound file name
	/// @return error code, 0 for succ, otherwise error code
	int Sound_readFromSoundFile(const char * szSoundFile);

	/// Check wave file format
	/// @param
	int Melder_checkWavFile (FILE *f, int *numberOfChannels, int *encoding,
		double *sampleRate, long *startOfData, long *numberOfSamples);

	/// Read audio file in float format
	/// Note: If rightBuffer is NULL, reads mono data or averaged stereo data into leftBuffer.
	/// If rightBuffer exists, read mono data into leftBuffer or stereo data into leftBuffer and rightBuffer.
	/// Buffers are base-1.
	int Melder_readAudioToFloat (FILE *f, int numberOfChannels, int encoding,
		double *leftBuffer, double *rightBuffer, long numberOfSamples);

	/// Save the sample of sound into a file
	/// @param szSampleFile - [in] sample file name
	/// @return error code, 0 for succ, otherwise error code
	int Save(const char * szSampleFile);

	/// Apply window of type windowShape to the sound
	void Sound_multiplyByWindow (enum kSound_windowShape windowShape);

	/// Extract a segment of sound frome pSource during t1 and t2
	/// Then apply window of type windowShape
	int Sound_extractPart (Sound * pSource, double t1, double t2, enum kSound_windowShape windowShape, double relativeWidth, bool preserveTimes);

	/// Get & Set functions
	double GetXmin()				const { return m_dXmin; }
	double GetXmax()				const { return m_dXmax; }
	long   GetNx()					const { return m_lNx;}
	double GetDx()					const { return m_dDx; }
	double GetX1()					const { return m_dX1; }
	long   GetNy()					const { return m_lNy; }
	double GetZatXY(long x, long y) const { return m_Z[x][y]; }

	/// Get channel pointer
	double * GetChannelPtr(long channel) { return m_Z[channel]; }

	/// Get the index of time x
	long Sampled_xToLowIndex (double x) { return (long) floor ((x - m_dX1) / m_dDx) + 1; }

private:
	/// Allocate memory for matrix m_Z
	/// @param row1 - [in] the start row
	/// @param row2 - [in] the end row
	/// @param col1 - [in] the start col
	/// @param col2 - [in] the end col
	/// @return error code, 0 for succ, otherwise error code
	int Alloc_matrix(long row1, long row2, long col1, long col2);

	/// Free memory for matrix m_Z
	/// @return error code, 0 for succ, otherwise error code
	int Free_matrix(long row1, long col1);

	/// Get 3-byte long int in little endian
	/// Auxiliary method
	long bingeti3LE (FILE *f);

	/// Get 4-byte long float in IEEE_FLOAT_32_LITTLE_ENDIAN format
	/// Auxiliary method
	double bingetr4LE(FILE *f);

	/// Get unsigned int
	/// Auxiliary method
	unsigned int bingetu1 (FILE *f);

	/// Get 4-byte long in little endian format
	/// Auxiliary method
	long bingeti4LE(FILE *f);

	/// Get 2-byte int in little endian format
	/// Auxiliary method
	int bingeti2LE(FILE *f);
};
