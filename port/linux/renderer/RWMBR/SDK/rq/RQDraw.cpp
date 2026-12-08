#include "RenderQueue.h"
#include "RQShader.h"

// the rate trace's (osw_linux.cpp): draws queued and the elements they draw, for its per-second line
extern unsigned portRateDraws;
extern unsigned long long portRateDrawIndices;

void RQDrawIndexed(RQShader *withShader, RQDrawMode mode, unsigned int count, void *indexOffset)
{
    portRateDraws++;
    portRateDrawIndices += count;
    withShader->Select();
    renderQueue->QueueCommand(rqDrawIndexed);
    {
        const unsigned int send = mode;
        renderQueue->QueueData(&send, sizeof(send));
    }
    {
        const unsigned int send = count;
        renderQueue->QueueData(&send, sizeof(send));
    }
    {
        const void *send = indexOffset;
        renderQueue->QueueData(&send, sizeof(send));
    }
    renderQueue->ApplyQueued();
}

void RQDrawNonIndexed(RQShader *withShader, RQDrawMode mode, unsigned int offset, unsigned int count)
{
    portRateDraws++;
    portRateDrawIndices += count;
    withShader->Select();
    renderQueue->QueueCommand(rqDrawNonIndexed);
    {
        const unsigned int send = mode;
        renderQueue->QueueData(&send, sizeof(send));
    }
    {
        const unsigned int send = offset;
        renderQueue->QueueData(&send, sizeof(send));
    }
    {
        const unsigned int send = count;
        renderQueue->QueueData(&send, sizeof(send));
    }
    renderQueue->ApplyQueued();
}
