/* NUMMatrix.h
** Transform from NUM.h & NUMarrays.c in Praat 5.0.20
** Allocate & free memory for matrix & vetor
**
**
** Author: Chunming Wei
** Data: 2008.05.08, created
** CCNT lab ZJU
*/

#pragma once

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <assert.h>
#include "Common.h"

class NUMMatrix
{
public:
	//default construction
	NUMMatrix(void);
	//default destruction
	~NUMMatrix(void);

	/// Allocate memory for matrix
	static void * Alloc_matrix(long elementSize, long row1, long row2, long col1, long col2);

	/// Free memory for matrix
	static void Free_matrix(long elementSize, void *m, long row1, long col1);

	/// Allocate memory for vector
	static void * Alloc_vector(long elementSize, long lo, long hi);

	/// Copy vector content from v to to between lo and hi
	static void CopyElements_vector (long elementSize, void *v, void *to, long lo, long hi);

	/// Free memory for vector
	static void Free_vector(long elementSize, void *v, long lo);

};
